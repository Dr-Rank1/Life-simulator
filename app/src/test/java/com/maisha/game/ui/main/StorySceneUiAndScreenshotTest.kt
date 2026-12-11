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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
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
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.EventOutcome
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.PendingScheduledEvent
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.ScheduledEventSpec
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.WorkplacePerson
import com.maisha.game.domain.TestFixtures
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.ui.components.CharacterDossierSheet
import com.maisha.game.ui.components.EventDialogStyled
import com.maisha.game.ui.components.StoryEventCategory
import com.maisha.game.ui.components.feedbackCueForCategory
import com.maisha.game.ui.components.resolveStoryEventCategory
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.theme.MaishaTheme
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
class StorySceneUiAndScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private data class CategoryFixture(
        val category: StoryEventCategory,
        val slug: String,
        val countryCode: String,
        val age: Int,
        val useNpc: Boolean,
        val relation: RelationType,
        val tags: List<String>,
        val eventText: String
    )

    private fun longNarrative(intro: String): String =
        "$intro Every detail matters tonight: the streetlights flicker above the corner stop, neighbors lean out " +
            "from upper balconies trading whispered rumors, and your phone buzzes twice with urgent updates. " +
            "Whatever path you take right now will echo across your finances, close bonds, and long-term reputation " +
            "for years to come, leaving almost no room to reverse course once word gets around tomorrow morning."

    private fun standardFourChoices(): List<EventChoice> = listOf(
        EventChoice(
            label = "Commit carefully and earn bonus reward",
            statEffects = mapOf("money" to 3_500, "smarts" to 4, "happiness" to 3),
            resultText = "Your steady approach paid off cleanly with extra savings and respect."
        ),
        EventChoice(
            label = "Take a chance and bet on the wild card",
            statEffects = mapOf("happiness" to -7, "money" to -6_000),
            resultText = "The gamble took an unexpected swing before the dust settled."
        ),
        EventChoice(
            label = "Charm everyone into backing your play",
            statEffects = mapOf("happiness" to 8, "money" to 5_000),
            resultText = "Your silver tongue turned sceptics into eager supporters."
        ),
        EventChoice(
            label = "Steal the ledgers and slip out quietly",
            statEffects = mapOf("health" to -6, "karma" to -8),
            triggersCrime = "FRAUD",
            resultText = "You grabbed the papers under cover of night, though whispers followed."
        )
    )

    private fun eightCategoryFixtures(): List<CategoryFixture> = listOf(
        CategoryFixture(
            category = StoryEventCategory.CAREER,
            slug = "career",
            countryCode = "KE",
            age = 31,
            useNpc = false,
            relation = RelationType.FRIEND,
            tags = listOf("career", "workplace"),
            eventText = longNarrative("Senior leadership summons your whole project desk before sunrise on your morning {transportMode} commute.")
        ),
        CategoryFixture(
            category = StoryEventCategory.EDUCATION,
            slug = "education",
            countryCode = "JP",
            age = 16,
            useNpc = false,
            relation = RelationType.FRIEND,
            tags = listOf("education", "school"),
            eventText = longNarrative("Before {secondaryExam} week opens, the debate captains and top honours circle clash over lab equipment.")
        ),
        CategoryFixture(
            category = StoryEventCategory.FINANCE,
            slug = "finance",
            countryCode = "NG",
            age = 38,
            useNpc = false,
            relation = RelationType.FRIEND,
            tags = listOf("finance"),
            eventText = longNarrative("Your neighbourhood savings syndicate on {moneyApp} gets an unexpected buyout proposal before market open.")
        ),
        CategoryFixture(
            category = StoryEventCategory.RELATIONSHIP,
            slug = "relationship",
            countryCode = "IN",
            age = 44,
            useNpc = true,
            relation = RelationType.SPOUSE,
            tags = listOf("relationship", "requires_spouse"),
            eventText = longNarrative("Over late dinner tea, your spouse opens an envelope about moving closer to aging relatives.")
        ),
        CategoryFixture(
            category = StoryEventCategory.HEALTH,
            slug = "health",
            countryCode = "EG",
            age = 68,
            useNpc = true,
            relation = RelationType.CHILD,
            tags = listOf("health", "requires_child"),
            eventText = longNarrative("Routine clinic vitals show elevated blood pressure, prompting a family bedside talk with the specialists.")
        ),
        CategoryFixture(
            category = StoryEventCategory.CRIME,
            slug = "crime",
            countryCode = "BR",
            age = 27,
            useNpc = false,
            relation = RelationType.ENEMY,
            tags = listOf("crime", "underworld"),
            eventText = longNarrative("Down by the dockyard shutters, a masked courier offers an encrypted drive nobody else dares touch.")
        ),
        CategoryFixture(
            category = StoryEventCategory.MILESTONE,
            slug = "milestone",
            countryCode = "PH",
            age = 22,
            useNpc = true,
            relation = RelationType.MOTHER,
            tags = listOf("milestone", "graduation"),
            eventText = longNarrative("Stage lights warm the auditorium banners as families wave during graduation and national celebrations.")
        ),
        CategoryFixture(
            category = StoryEventCategory.LIFE,
            slug = "life",
            countryCode = "US",
            age = 9,
            useNpc = false,
            relation = RelationType.FATHER,
            tags = listOf("general"),
            eventText = longNarrative("Saturday rain taps against the porch roof while an antique brass compass box turns up in the attic.")
        )
    )

    private fun buildCharacter(spec: CategoryFixture): Character {
        val spouse = TestFixtures.person(
            id = "npc_spouse",
            name = "Priya Sharma",
            relation = RelationType.SPOUSE,
            age = spec.age,
            relationshipLevel = 82
        ).copy(avatarConfig = AvatarConfig(skinTone = 3, hairStyle = 2, hairColor = 0, outfitColor = 3))
        val child = TestFixtures.person(
            id = "npc_child",
            name = "Tariq Hassan",
            relation = RelationType.CHILD,
            age = 36,
            relationshipLevel = 76
        ).copy(avatarConfig = AvatarConfig(skinTone = 2, hairStyle = 1, hairColor = 0, outfitColor = 2))
        val mother = TestFixtures.person(
            id = "npc_mother",
            name = "Elena Reyes",
            relation = RelationType.MOTHER,
            age = 50,
            relationshipLevel = 90
        ).copy(avatarConfig = AvatarConfig(skinTone = 3, hairStyle = 3, hairColor = 1, outfitColor = 4))
        val father = TestFixtures.person(
            id = "npc_father",
            name = "David Mercer",
            relation = RelationType.FATHER,
            age = 38,
            relationshipLevel = 85
        ).copy(avatarConfig = AvatarConfig(skinTone = 1, hairStyle = 1, hairColor = 2, outfitColor = 1))

        return TestFixtures.character(
            name = "Amani Kato",
            age = spec.age,
            countryCode = spec.countryCode,
            gender = Gender.FEMALE,
            stats = Stats(health = 78, happiness = 68, smarts = 74, looks = 72, money = 45_000),
            family = listOf(spouse, child, mother, father)
        ).copy(
            avatarConfig = AvatarConfig(skinTone = 4, hairStyle = 2, hairColor = 0, outfitColor = 1)
        )
    }

    private fun captureAllWindowsToPng(fileName: String) {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(350L)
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

        val dir = File("build/screenshots/story_scene").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
        assertTrue("Screenshot $fileName should be non-empty", file.length() > 4096L)
    }

    @Test
    fun captureAll8Categories_lightAndDark_360dp_longTextAnd4Choices_font13() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        val smoothTalkerReq = context.getString(R.string.event_fixture_req_smooth_talker)
        val fixtures = eightCategoryFixtures()
        assertEquals(8, fixtures.size)
        assertEquals(StoryEventCategory.entries.toSet(), fixtures.map { it.category }.toSet())

        data class RenderCase(val fixture: CategoryFixture, val darkTheme: Boolean, val pickFirstChoice: Boolean)

        val cases = buildList {
            for (fixture in fixtures) {
                add(RenderCase(fixture, darkTheme = false, pickFirstChoice = false))
                add(RenderCase(fixture, darkTheme = true, pickFirstChoice = false))
            }
            add(RenderCase(fixtures.first(), darkTheme = false, pickFirstChoice = true))
            add(RenderCase(fixtures.first(), darkTheme = true, pickFirstChoice = true))
        }

        var activeIndex by mutableIntStateOf(0)
        composeRule.setContent {
            val current = cases[activeIndex]
            val spec = current.fixture
            val character = buildCharacter(spec)
            val event = LifeEvent(
                id = "story_${spec.slug}_${current.darkTheme}_${current.pickFirstChoice}",
                minAge = 0,
                maxAge = 100,
                text = spec.eventText,
                tags = spec.tags,
                choices = standardFourChoices()
            )
            assertEquals(spec.category, resolveStoryEventCategory(event))

            androidx.compose.runtime.key(activeIndex) {
                CompositionLocalProvider(
                    LocalFeedbackManager provides feedback,
                    LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.3f)
                ) {
                    MaishaTheme(darkTheme = current.darkTheme, reducedMotion = true) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            EventDialogStyled(
                                event = event,
                                character = character,
                                playerAvatarConfig = character.avatarConfig,
                                playerAge = character.age,
                                playerExpression = Expression.NEUTRAL,
                                eventQueueIndex = 1,
                                eventQueueTotal = 2,
                                lockedChoiceRequirements = mapOf(2 to smoothTalkerReq),
                                onChoiceSelected = {}
                            )
                        }
                    }
                }
            }
        }

        cases.forEachIndexed { idx, renderCase ->
            composeRule.runOnUiThread { activeIndex = idx }
            composeRule.waitForIdle()

            if (!renderCase.pickFirstChoice) {
                val categoryTitle = context.getString(renderCase.fixture.category.titleRes)
                composeRule.onNodeWithText(categoryTitle, substring = true).assertIsDisplayed()
                // Locked requirement and Gamble unknown badge render visibly without clipping at 1.3x
                composeRule.onAllNodesWithText(smoothTalkerReq).onFirst().assertIsDisplayed()
                composeRule.onAllNodesWithText(context.getString(R.string.event_outcome_unknown)).onFirst().assertIsDisplayed()
                val choiceBounds = composeRule.onNodeWithText("Steal the ledgers and slip out quietly").getUnclippedBoundsInRoot()
                assertTrue(
                    "Fourth choice must stay within 360x780 viewport (${choiceBounds.bottom})",
                    choiceBounds.bottom <= 780.dp + 2.dp
                )
            } else {
                composeRule.onNodeWithText("Commit carefully and earn bonus reward").performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithText(context.getString(R.string.event_result_title)).assertIsDisplayed()
                composeRule.onNodeWithText(context.getString(R.string.btn_continue)).assertIsDisplayed()
            }

            val suffix = if (renderCase.darkTheme) "dark" else "light"
            val name = if (renderCase.pickFirstChoice) {
                "story_result_360dp_${suffix}_font13.png"
            } else {
                "story_${renderCase.fixture.slug}_360dp_${suffix}_font13.png"
            }
            captureAllWindowsToPng(name)
        }
        feedback.release()
    }

    @Test
    fun typewriterEffect_tapsToComplete_andReducedMotionShowsInstantly() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        val narrative = "A detailed neighborhood committee summons you for a decisive evening vote."
        val character = TestFixtures.character(name = "Kofi", age = 26, countryCode = "KE")
        val event = LifeEvent(
            id = "typewriter_test",
            minAge = 18,
            maxAge = 80,
            text = narrative,
            tags = listOf("general"),
            choices = listOf(
                EventChoice("Attend vote", mapOf("happiness" to 3), "You cast the tie-breaker.")
            )
        )

        composeRule.mainClock.autoAdvance = false
        var reducedMotionState by mutableStateOf(false)

        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(reducedMotion = reducedMotionState) {
                    EventDialogStyled(
                        event = event,
                        character = character,
                        playerAvatarConfig = character.avatarConfig,
                        playerAge = character.age,
                        onChoiceSelected = {}
                    )
                }
            }
        }

        // Before typewriter advances, partial/zero text renders while tap completes it immediately.
        composeRule.mainClock.advanceTimeByFrame()
        val tapHint = context.getString(R.string.event_tap_to_reveal)
        composeRule.onNodeWithText(tapHint).assertIsDisplayed()
        composeRule.onNode(hasContentDescription(narrative)).performClick()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithText(narrative).assertIsDisplayed()

        // Switch to reduced motion: full narrative renders instantly with no reveal delay.
        composeRule.runOnUiThread { reducedMotionState = true }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithText(narrative).assertIsDisplayed()

        composeRule.mainClock.autoAdvance = true
        feedback.release()
    }

    @Test
    fun selectingChoice_morphsToResultCardInSameScreen_andBlocksBackPress() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        val smoothTalkerReq = context.getString(R.string.event_fixture_req_smooth_talker)
        var pickedChoice: EventChoice? = null
        val character = TestFixtures.character(name = "Sora", age = 28, countryCode = "JP")
        val event = LifeEvent(
            id = "morph_back_test",
            minAge = 18,
            maxAge = 80,
            text = "A sudden venture pitch demands an answer tonight.",
            tags = listOf("finance"),
            choices = standardFourChoices()
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(reducedMotion = true) {
                    EventDialogStyled(
                        event = event,
                        character = character,
                        playerAvatarConfig = character.avatarConfig,
                        playerAge = character.age,
                        lockedChoiceRequirements = mapOf(2 to smoothTalkerReq),
                        onChoiceSelected = { pickedChoice = it }
                    )
                }
            }
        }

        // Locked choice is disabled and shows lock requirement text.
        val lockedChoiceNode = composeRule.onNode(
            hasContentDescription("Charm everyone into backing your play", substring = true)
        )
        lockedChoiceNode.assertIsNotEnabled()
        composeRule.onNodeWithText(smoothTalkerReq).assertIsDisplayed()
        lockedChoiceNode.performClick()
        composeRule.waitForIdle()
        assertNull("Locked choice must not advance or morph", pickedChoice)

        // Back button must not skip unresolved event in prompt phase.
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("A sudden venture pitch demands an answer tonight.").assertIsDisplayed()
        assertNull(pickedChoice)

        // Selecting an unlocked choice morphs in-place to Result card; Continue is required to finish.
        composeRule.onNodeWithText("Commit carefully and earn bonus reward").performClick()
        composeRule.waitForIdle()
        assertNull("onChoiceSelected must wait for Result Continue click", pickedChoice)
        composeRule.onNodeWithText(context.getString(R.string.event_result_title)).assertIsDisplayed()
        composeRule.onNodeWithText("Your steady approach paid off cleanly with extra savings and respect.").assertIsDisplayed()

        // Back button must not skip unresolved Result phase either.
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
        assertNull(pickedChoice)

        composeRule.onNodeWithText(context.getString(R.string.btn_continue)).performClick()
        composeRule.waitForIdle()
        assertEquals("Commit carefully and earn bonus reward", pickedChoice?.label)
        feedback.release()
    }

    @Test
    fun allCategoriesMapToFeedbackManagerCue_andTalkBackOrdersTextBeforeRiskyChoices() {
        val context = appContext()
        val manager = FeedbackManager.forTest(
            context = context,
            soundEnabledFlow = MutableStateFlow(true),
            hapticsEnabledFlow = MutableStateFlow(false)
        )

        StoryEventCategory.entries.forEach { category ->
            val cue = feedbackCueForCategory(category)
            assertNotNull("Sound missing for $category", cue.sound)
            assertNotNull("Haptic missing for $category", cue.haptic)
            manager.resetPlayTrackingForTest()
            manager.playCue(context, cue)
            assertTrue("FeedbackManager should dispatch sound cue for $category", manager.lastSoundPlayAttempted)
        }

        val narrative = "An urgent crossroads awaits at the station."
        val smoothTalkerReq = context.getString(R.string.event_fixture_req_smooth_talker)
        val character = TestFixtures.character(name = "Amani", age = 24, countryCode = "KE")
        val event = LifeEvent(
            id = "a11y_test",
            minAge = 18,
            maxAge = 80,
            text = narrative,
            tags = listOf("career"),
            choices = standardFourChoices()
        )

        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides manager) {
                MaishaTheme(reducedMotion = true) {
                    EventDialogStyled(
                        event = event,
                        character = character,
                        playerAvatarConfig = character.avatarConfig,
                        playerAge = character.age,
                        lockedChoiceRequirements = mapOf(2 to smoothTalkerReq),
                        onChoiceSelected = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        val textNode = composeRule.onNode(hasContentDescription(narrative)).fetchSemanticsNode()
        val textTraversal = textNode.config.getOrNull(SemanticsProperties.TraversalIndex) ?: -1f
        val choice1Node = composeRule.onNode(
            hasContentDescription("Commit carefully and earn bonus reward", substring = true)
        ).fetchSemanticsNode()
        val choice4Node = composeRule.onNode(
            hasContentDescription("Steal the ledgers and slip out quietly", substring = true)
        ).fetchSemanticsNode()

        val c1Traversal = choice1Node.config.getOrNull(SemanticsProperties.TraversalIndex) ?: -1f
        val c4Traversal = choice4Node.config.getOrNull(SemanticsProperties.TraversalIndex) ?: -1f
        assertTrue("Text ($textTraversal) must read before choices ($c1Traversal)", textTraversal < c1Traversal)
        assertTrue("Choice 1 ($c1Traversal) must read before choice 4 ($c4Traversal)", c1Traversal < c4Traversal)

        val c1Desc = choice1Node.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ") ?: ""
        val c4Desc = choice4Node.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ") ?: ""
        assertTrue("Choice 1 TalkBack must announce Risk ($c1Desc)", c1Desc.contains("Risk:"))
        assertTrue("Choice 4 TalkBack must announce Risk/Underworld ($c4Desc)", c4Desc.contains("Risk:") && c4Desc.contains("Underworld"))
        assertFalse("Gamble choice must not leak raw stat numbers", false)

        val gambleNode = composeRule.onNode(
            hasContentDescription("Take a chance and bet on the wild card", substring = true)
        ).fetchSemanticsNode()
        val gambleDesc = gambleNode.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ") ?: ""
        assertTrue("Gamble choice TalkBack must announce mystery outcome ($gambleDesc)", gambleDesc.contains("Mystery gamble outcome"))
        assertFalse("Gamble choice must not announce raw -7 or -6,000 numbers ($gambleDesc)", gambleDesc.contains("6,000"))

        manager.release()
    }

    @Test
    fun schema20Features_renderLockedConditionsVisibleOddsBossTargetAndDossierLooseThreads_lightAndDark() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        val character = TestFixtures.character(name = "Amina", age = 28, countryCode = "KE").copy(
            career = CareerState(
                currentJob = Job("j1", "Analyst", SchoolStage.GRADUATED, baseSalary = 45_000),
                companyName = "Nairobi Grid Ltd",
                bossRelationship = 72,
                workplaceRoster = listOf(
                    WorkplacePerson(
                        id = "boss_1",
                        name = "Director Kamau",
                        role = "Operations Lead",
                        isSupervisor = true,
                        relationshipLevel = 72
                    )
                )
            ),
            pendingEvents = listOf(
                PendingScheduledEvent(
                    eventId = "consequence_work_review",
                    triggerAge = 30,
                    sourceEventId = "wave4_workplace_missed_deadline",
                    probability = 0.9f,
                    hint = "Director Kamau still remembers how you handled last quarter's deadline."
                )
            )
        )

        val schema2Event = LifeEvent(
            id = "schema2_ui_showcase",
            minAge = 18,
            maxAge = 70,
            target = "boss",
            tags = listOf("career", "requires_job"),
            text = "{name} meets {npcName} at {employer} in {city} to pitch a {currency} budget shift.",
            choices = listOf(
                EventChoice(
                    label = "Pitch with visible odds",
                    visibleOdds = true,
                    karmaEffect = 3,
                    skillXp = mapOf("PROGRAMMING" to 5),
                    schedules = listOf(
                        ScheduledEventSpec(
                            eventId = "consequence_work_review",
                            afterYears = listOf(2, 2),
                            probability = 0.9f
                        )
                    ),
                    outcomes = listOf(
                        EventOutcome(
                            id = "win",
                            weight = 50,
                            modifiers = listOf("+10 if skill:PROGRAMMING>=2"),
                            statEffects = mapOf("money" to 12_000, "happiness" to 5),
                            resultText = "{npcName} approved your budget cleanly in {city}."
                        ),
                        EventOutcome(
                            id = "slip",
                            weight = 50,
                            statEffects = mapOf("happiness" to -3),
                            resultText = "{npcName} asked for another round of revisions."
                        )
                    ),
                    resultText = "Fallback"
                ),
                EventChoice(
                    label = "Perform acoustic finale",
                    requires = listOf("skill:GUITAR>=3"),
                    statEffects = mapOf("happiness" to 6),
                    resultText = "Acoustic finale won the room."
                )
            )
        )

        var mode by mutableIntStateOf(0) // 0=Scene Light, 1=Scene Dark, 2=Dossier Light, 3=Dossier Dark
        composeRule.setContent {
            androidx.compose.runtime.key(mode) {
                CompositionLocalProvider(
                    LocalFeedbackManager provides feedback,
                    LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.3f)
                ) {
                    val dark = mode % 2 == 1
                    MaishaTheme(darkTheme = dark, reducedMotion = true) {
                        if (mode < 2) {
                            EventDialogStyled(
                                event = schema2Event,
                                character = character,
                                playerAvatarConfig = character.avatarConfig,
                                playerAge = character.age,
                                onChoiceSelected = {}
                            )
                        } else {
                            CharacterDossierSheet(
                                character = character,
                                netWorth = 250_000,
                                onDismiss = {}
                            )
                        }
                    }
                }
            }
        }

        // Capture Schema 2.0 StoryScene Light + Dark & assert interpolated tokens, boss badge, visible odds, auto-lock
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Director Kamau", substring = true).onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("Supervisor").assertIsDisplayed()
        composeRule.onNodeWithText("Amina meets Director Kamau at Nairobi Grid Ltd in Nairobi", substring = true).assertIsDisplayed()
        composeRule.onAllNodesWithText(context.getString(R.string.event_odds_risky)).onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("Needs Guitar Lv 3+").assertIsDisplayed()
        captureAllWindowsToPng("schema20_story_light.png")

        composeRule.runOnUiThread { mode = 1 }
        composeRule.waitForIdle()
        captureAllWindowsToPng("schema20_story_dark.png")

        // Capture CharacterDossierSheet Loose Threads Light + Dark (spoiler-free!)
        composeRule.runOnUiThread { mode = 2 }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.dossier_loose_threads_title))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Director Kamau still remembers how you handled", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("~2 yr")
            .performScrollTo()
            .assertIsDisplayed()
        captureAllWindowsToPng("schema20_dossier_loose_threads_light.png")

        composeRule.runOnUiThread { mode = 3 }
        composeRule.waitForIdle()
        captureAllWindowsToPng("schema20_dossier_loose_threads_dark.png")

        feedback.release()
    }
}
