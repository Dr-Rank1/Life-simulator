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
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CriminalRecord
import com.maisha.game.data.model.FamilyAlliance
import com.maisha.game.data.model.FamilyFeud
import com.maisha.game.data.model.FamilyHeritageTag
import com.maisha.game.data.model.MilestoneKind
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.Pet
import com.maisha.game.data.model.PetSpecies
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.RelationshipMilestone
import com.maisha.game.data.model.RelationshipStage
import com.maisha.game.data.model.SocialBondType
import com.maisha.game.data.model.SocialEcosystemState
import com.maisha.game.data.model.Stats
import com.maisha.game.domain.InteractionType
import com.maisha.game.domain.TestFixtures
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.avatar.AvatarBitmapCache
import com.maisha.game.ui.components.DatingMatchSheet
import com.maisha.game.ui.components.PersonDetailSheet
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.theme.MaishaTheme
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
import kotlin.system.measureNanoTime

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xhdpi")
class FamilyRedesignUiAndScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun appContext(): Context = ApplicationProvider.getApplicationContext()

    private fun uiStateFor(character: Character): LifeUiState = LifeUiState(
        character = character,
        isLoading = false,
        tipsLoaded = true,
        seenTipIds = setOf("family_dating_tip", "family_detail_tip")
    )

    private fun avatarForIndex(i: Int): AvatarConfig = AvatarConfig(
        skinTone = i % AvatarConfig.SKIN_TONE_COUNT,
        hairStyle = i % AvatarConfig.HAIR_STYLE_COUNT,
        hairColor = i % AvatarConfig.HAIR_COLOR_COUNT,
        outfitColor = i % AvatarConfig.OUTFIT_COLOR_COUNT,
        accessoryId = if (i % 3 == 0) i % AvatarConfig.ACCESSORY_COUNT else null
    )

    private fun roster12Character(): Character {
        val spouse = TestFixtures.person(
            id = "spouse_1",
            name = "Zuri Mensah",
            relation = RelationType.SPOUSE,
            age = 31,
            relationshipLevel = 84,
            isMarried = true
        ).copy(
            occupation = "Architect",
            crazy = 28,
            dateOfPartnership = 22,
            stage = RelationshipStage.MARRIED,
            prenupSigned = true,
            avatarConfig = avatarForIndex(1),
            interactedTypesThisYear = listOf(InteractionType.SPEND_TIME.name, InteractionType.COMPLIMENT.name),
            milestones = listOf(
                RelationshipMilestone(ageAtEvent = 19, description = "First coffee", kind = MilestoneKind.STARTED_DATING.name, subjectName = "Zuri Mensah"),
                RelationshipMilestone(ageAtEvent = 22, description = "Shared summer trip", kind = MilestoneKind.TRAVELED_TOGETHER.name, subjectName = "Zuri Mensah"),
                RelationshipMilestone(ageAtEvent = 24, description = "Wedding ceremony", kind = MilestoneKind.MARRIED.name, subjectName = "Zuri Mensah"),
                RelationshipMilestone(ageAtEvent = 28, description = "Gift exchange", kind = MilestoneKind.THOUGHTFUL_GIFT.name, subjectName = "Zuri Mensah"),
                RelationshipMilestone(ageAtEvent = 31, description = "Career milestone", kind = MilestoneKind.CAREER_MILESTONE.name, subjectName = "Zuri Mensah", interactionType = InteractionType.CELEBRATE_MILESTONE.name)
            )
        )
        val mother = TestFixtures.person(
            id = "mother_1",
            name = "Grace Mensah",
            relation = RelationType.MOTHER,
            age = 58,
            relationshipLevel = 88
        ).copy(occupation = "Teacher", avatarConfig = avatarForIndex(2))
        val father = TestFixtures.person(
            id = "father_1",
            name = "Samuel Mensah",
            relation = RelationType.FATHER,
            age = 60,
            relationshipLevel = 76
        ).copy(occupation = "Engineer", alive = false, avatarConfig = avatarForIndex(3))
        val sibling1 = TestFixtures.person(
            id = "sib_1",
            name = "Kojo Mensah",
            relation = RelationType.SIBLING,
            age = 29,
            relationshipLevel = 62
        ).copy(occupation = "Designer", avatarConfig = avatarForIndex(4))
        val sibling2 = TestFixtures.person(
            id = "sib_2",
            name = "Efua Mensah",
            relation = RelationType.SIBLING,
            age = 26,
            relationshipLevel = 44
        ).copy(occupation = "Nurse", avatarConfig = avatarForIndex(5))
        val child1 = TestFixtures.person(
            id = "child_1",
            name = "Nia Mensah",
            relation = RelationType.CHILD,
            age = 20,
            relationshipLevel = 79
        ).copy(occupation = "Student", avatarConfig = avatarForIndex(6))
        val child2 = TestFixtures.person(
            id = "child_2",
            name = "Kofi Mensah",
            relation = RelationType.CHILD,
            age = 7,
            relationshipLevel = 92
        ).copy(avatarConfig = avatarForIndex(7))
        val grandchild = TestFixtures.person(
            id = "gc_1",
            name = "Tia Mensah",
            relation = RelationType.GRANDCHILD,
            age = 2,
            relationshipLevel = 85
        ).copy(avatarConfig = avatarForIndex(8))
        val friend1 = TestFixtures.person(
            id = "friend_1",
            name = "Kenji Sato",
            relation = RelationType.BEST_FRIEND,
            age = 32,
            relationshipLevel = 81
        ).copy(occupation = "Producer", avatarConfig = avatarForIndex(9))
        val friend2 = TestFixtures.person(
            id = "friend_2",
            name = "Sofia Lima",
            relation = RelationType.FRIEND,
            age = 30,
            relationshipLevel = 66
        ).copy(occupation = "Reporter", avatarConfig = avatarForIndex(10))
        val mentor = TestFixtures.person(
            id = "mentor_1",
            name = "Elena Rossi",
            relation = RelationType.FRIEND,
            age = 54,
            relationshipLevel = 74
        ).copy(
            occupation = "Partner",
            socialBond = SocialBondType.BENEFACTOR_MENTOR,
            avatarConfig = avatarForIndex(11)
        )
        val rival = TestFixtures.person(
            id = "rival_1",
            name = "Viktor Novak",
            relation = RelationType.ENEMY,
            age = 34,
            relationshipLevel = 18
        ).copy(
            occupation = "Broker",
            crazy = 82,
            socialBond = SocialBondType.RECURRING_RIVAL,
            avatarConfig = avatarForIndex(12)
        )

        val pets = listOf(
            Pet(id = "pet_1", name = "Biscuit", species = PetSpecies.DOG, age = 4, health = 86, relationshipLevel = 78),
            Pet(id = "pet_2", name = "Miso", species = PetSpecies.CAT, age = 2, health = 92, relationshipLevel = 64)
        )

        val ecosystem = SocialEcosystemState(
            familyHeritage = FamilyHeritageTag.PROSPEROUS_DYNASTY,
            communityStandingScore = 76,
            activeAlliances = listOf(
                FamilyAlliance(
                    id = "ally_1",
                    allyFamilyName = "Osei Guild",
                    trustLevel = 78,
                    pactReason = "Backed your studio expansion"
                )
            ),
            activeFeuds = listOf(
                FamilyFeud(
                    id = "feud_1",
                    rivalFamilyName = "Vargas Syndicate",
                    intensity = 64,
                    originReason = "Disputed harbor contract"
                )
            )
        )

        return TestFixtures.character(
            name = "Kwame Mensah",
            age = 32,
            countryCode = "GH",
            stats = Stats(health = 82, happiness = 78, smarts = 75, looks = 72, money = 45_000),
            family = listOf(
                spouse, mother, father, sibling1, sibling2,
                child1, child2, grandchild, friend1, friend2, mentor, rival
            ),
            pets = pets,
            socialEcosystem = ecosystem
        )
    }

    private fun dynasty30Character(): Character {
        val people = buildList<Person> {
            add(TestFixtures.person(id = "p_m", name = "Grace Mensah", relation = RelationType.MOTHER, age = 64, relationshipLevel = 84).copy(avatarConfig = avatarForIndex(1)))
            add(TestFixtures.person(id = "p_f", name = "Samuel Mensah", relation = RelationType.FATHER, age = 66, relationshipLevel = 72).copy(alive = false, avatarConfig = avatarForIndex(2)))
            add(TestFixtures.person(id = "sp_1", name = "Zuri Mensah", relation = RelationType.SPOUSE, age = 38, isMarried = true, relationshipLevel = 88).copy(avatarConfig = avatarForIndex(3)))
            repeat(4) { i ->
                add(TestFixtures.person(id = "sib_$i", name = "Sibling ${i + 1}", relation = RelationType.SIBLING, age = 32 + i, relationshipLevel = 55 + i * 5).copy(avatarConfig = avatarForIndex(4 + i)))
            }
            repeat(6) { i ->
                add(TestFixtures.person(id = "ch_$i", name = "Child ${i + 1}", relation = RelationType.CHILD, age = 8 + i * 2, relationshipLevel = 65 + i * 4).copy(avatarConfig = avatarForIndex(8 + i)))
            }
            repeat(5) { i ->
                add(TestFixtures.person(id = "gc_$i", name = "Grandkid ${i + 1}", relation = RelationType.GRANDCHILD, age = 1 + i, relationshipLevel = 80).copy(avatarConfig = avatarForIndex(14 + i)))
            }
            repeat(12) { i ->
                val deceased = i == 4 || i == 9
                add(
                    TestFixtures.person(
                        id = "ci_$i",
                        name = "Contact ${i + 1}",
                        relation = if (i % 4 == 0) RelationType.BEST_FRIEND else RelationType.FRIEND,
                        age = 30 + i,
                        relationshipLevel = 35 + i * 5
                    ).copy(alive = !deceased, avatarConfig = avatarForIndex(19 + i))
                )
            }
        }
        return TestFixtures.character(
            name = "Kwame Mensah",
            age = 40,
            countryCode = "US",
            family = people,
            stats = Stats(health = 80, happiness = 75, smarts = 74, looks = 70, money = 120_000)
        )
    }

    private fun inmateCharacter(): Character = TestFixtures.character(
        name = "Devon Reyes",
        age = 29,
        countryCode = "US",
        criminalRecord = CriminalRecord(
            currentlyIncarcerated = true,
            yearsRemaining = 4,
            totalSentenceYears = 4
        ),
        family = listOf(
            TestFixtures.person(id = "m_1", name = "Clara Reyes", relation = RelationType.MOTHER, age = 56, relationshipLevel = 72)
        )
    )

    private fun emptyCharacter(): Character = TestFixtures.character(
        name = "Taro Tan",
        age = 24,
        countryCode = "JP",
        stats = Stats(health = 85, happiness = 72, smarts = 74, looks = 68, money = 5_000)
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

        val dir = File("build/screenshots/family_redesign").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
        assertTrue("Screenshot $fileName should be non-empty", file.length() > 4096L)
    }

    @Test
    fun familyScreen_12PersonRoster_listTreeAndEcosystem_lightAndDark_font13() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        val roster = roster12Character()
        var darkMode by mutableStateOf(false)
        var clickedMember by mutableStateOf<Person?>(null)
        var reconciledRivalId by mutableStateOf<String?>(null)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    FamilyScreen(
                        character = roster,
                        uiState = uiStateFor(roster),
                        snackbarHostState = SnackbarHostState(),
                        onMemberClick = { clickedMember = it },
                        onMemberDismiss = {},
                        onPetClick = {},
                        onPetDismiss = {},
                        onPetCare = { _, _ -> },
                        onInteraction = { _, _, _ -> },
                        onMessageDismissed = {},
                        onFindDate = {},
                        onSeekFriendship = {},
                        onDismissDatingProspects = {},
                        onStartDating = {},
                        onPropose = {},
                        onBreakUp = {},
                        onHaveChild = {},
                        onRelationshipMessageDismissed = {},
                        onDismissFamilyDatingTip = {},
                        onDismissFamilyDetailTip = {},
                        onThrowParty = {},
                        onReconcileRivalry = { reconciledRivalId = it }
                    )
                }
            }
        }

        // Verify Ecosystem Next-Step CTAs & touch targets >= 48dp
        val makePeaceText = context.getString(R.string.ecosystem_rival_action)
        val callFavorText = context.getString(R.string.ecosystem_alliance_action)
        val resolveFeudText = context.getString(R.string.ecosystem_feud_action)
        composeRule.onNodeWithText(makePeaceText).assertIsDisplayed()
        composeRule.onNodeWithText(callFavorText).assertIsDisplayed()
        composeRule.onNodeWithText(resolveFeudText).performScrollTo().assertIsDisplayed()
        val peaceBounds = composeRule.onNodeWithText(makePeaceText).getUnclippedBoundsInRoot()
        assertTrue("Ecosystem CTA height >= 48dp", (peaceBounds.bottom - peaceBounds.top) >= 48.dp)

        // Capture List view Light & Dark (ecosystem top + scrolled roster cards)
        captureWindowToPng("family_roster_12_light_f13.png")
        composeRule.onNodeWithTag("family_roster_list").performScrollToNode(hasText("Grace Mensah"))
        captureWindowToPng("family_roster_cards_light_f13.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("family_roster_cards_dark_f13.png")
        composeRule.onNodeWithTag("family_roster_list").performScrollToNode(hasText(makePeaceText))
        captureWindowToPng("family_roster_12_dark_f13.png")

        // Verify Make Peace CTA wiring
        composeRule.onNodeWithText(makePeaceText).performScrollTo().performClick()
        assertEquals("rival_1", reconciledRivalId)

        // Verify filter segmentation works
        composeRule.onNodeWithText(context.getString(R.string.chip_family_friends)).performClick()
        composeRule.onNodeWithTag("family_roster_list").performScrollToNode(hasText("Kenji Sato"))
        composeRule.onNodeWithText("Kenji Sato").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.chip_family_all)).performClick()

        // Switch to Canvas Tree view & capture Light & Dark
        composeRule.runOnUiThread { darkMode = false }
        composeRule.onNodeWithTag("family_toggle_tree").performClick()
        composeRule.onNodeWithTag("family_tree_viewport").assertIsDisplayed()
        captureWindowToPng("family_tree_12_light_f13.png")

        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("family_tree_12_dark_f13.png")

        // Tapping a node in Tree opens detail handler
        composeRule.onNodeWithTag("family_tree_node_spouse_1").performClick()
        assertNotNull(clickedMember)
        assertEquals("spouse_1", clickedMember?.id)
    }

    @Test
    fun familyTree_30NodesOnLowTier_pansWithZeroBitmapMisses() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        val dynasty = dynasty30Character()
        AvatarBitmapCache.clearForTest()

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = false, performanceTier = PerformanceTier.LOW) {
                    FamilyScreen(
                        character = dynasty,
                        uiState = uiStateFor(dynasty),
                        snackbarHostState = SnackbarHostState(),
                        onMemberClick = {},
                        onMemberDismiss = {},
                        onPetClick = {},
                        onPetDismiss = {},
                        onPetCare = { _, _ -> },
                        onInteraction = { _, _, _ -> },
                        onMessageDismissed = {},
                        onFindDate = {},
                        onSeekFriendship = {},
                        onDismissDatingProspects = {},
                        onStartDating = {},
                        onPropose = {},
                        onBreakUp = {},
                        onHaveChild = {},
                        onRelationshipMessageDismissed = {},
                        onDismissFamilyDatingTip = {},
                        onDismissFamilyDetailTip = {},
                        onThrowParty = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("family_toggle_tree").performClick()
        composeRule.onNodeWithTag("family_tree_viewport").assertIsDisplayed()
        captureWindowToPng("family_tree_30nodes_low_light_f13.png")

        val missesBeforePan = AvatarBitmapCache.missCount()
        assertTrue("All unique 30+ tree avatars cached before pan (size=${AvatarBitmapCache.size()})", AvatarBitmapCache.size() >= 20)

        val panDurationNs = measureNanoTime {
            composeRule.onNodeWithTag("family_tree_viewport").performTouchInput {
                swipeLeft(startX = centerX + 120f, endX = centerX - 180f)
                swipeUp(startY = centerY + 140f, endY = centerY - 220f)
                swipeRight(startX = centerX - 120f, endX = centerX + 120f)
            }
            composeRule.waitForIdle()
        }
        val missesAfterPan = AvatarBitmapCache.missCount()
        println("[PERF] familyTree30LowTier pan=${"%.1f".format(panDurationNs / 1_000_000.0)}ms cacheSize=${AvatarBitmapCache.size()} missesBefore=$missesBeforePan missesAfter=$missesAfterPan")
        assertEquals("Panning 30-node tree must not re-render cached avatar bitmaps", missesBeforePan, missesAfterPan)
        assertTrue("Pan sequence should stay responsive under 2500ms", panDurationNs / 1_000_000.0 < 2500.0)
        captureWindowToPng("family_tree_30nodes_low_panned_f13.png")
    }

    @Test
    fun familyScreen_emptyAndIncarcerated_lightAndDark_font13() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        var activeChar by mutableStateOf(emptyCharacter())
        var darkMode by mutableStateOf(false)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    FamilyScreen(
                        character = activeChar,
                        uiState = uiStateFor(activeChar),
                        snackbarHostState = SnackbarHostState(),
                        onMemberClick = {},
                        onMemberDismiss = {},
                        onPetClick = {},
                        onPetDismiss = {},
                        onPetCare = { _, _ -> },
                        onInteraction = { _, _, _ -> },
                        onMessageDismissed = {},
                        onFindDate = {},
                        onSeekFriendship = {},
                        onDismissDatingProspects = {},
                        onStartDating = {},
                        onPropose = {},
                        onBreakUp = {},
                        onHaveChild = {},
                        onRelationshipMessageDismissed = {},
                        onDismissFamilyDatingTip = {},
                        onDismissFamilyDetailTip = {},
                        onThrowParty = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.empty_family_title)).assertIsDisplayed()
        captureWindowToPng("family_empty_light_f13.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("family_empty_dark_f13.png")

        composeRule.runOnUiThread {
            activeChar = inmateCharacter()
            darkMode = false
        }
        composeRule.onNodeWithText(context.getString(R.string.family_prison_notice)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.btn_find_date)).assertDoesNotExist()
        captureWindowToPng("family_inmate_light_f13.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("family_inmate_dark_f13.png")
    }

    @Test
    fun personDetailSheet_profileMemoriesTimelineAndCooldown_lightAndDark_font13() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        val member = roster12Character().family.first { it.id == "spouse_1" }
        var darkMode by mutableStateOf(false)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        PersonDetailSheet(
                            member = member,
                            playerCountryCode = "GH",
                            playerMoney = 45_000,
                            playerAge = 32,
                            isIncarcerated = false,
                            isMarried = true,
                            relationLabel = context.getString(R.string.relation_spouse),
                            onInteraction = { _, _ -> },
                            onPropose = {},
                            onBreakUp = {},
                            onHaveChild = {}
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.person_recent_memories_title)).assertIsDisplayed()
        captureWindowToPng("person_detail_light_f13.png")
        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("person_detail_dark_f13.png")

        composeRule.runOnUiThread { darkMode = false }
        composeRule.onNodeWithText(context.getString(R.string.person_timeline_title)).performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText(context.getString(R.string.person_action_cooldown)).onFirst().performScrollTo().assertIsDisplayed()
        captureWindowToPng("person_detail_actions_light_f13.png")
    }

    @Test
    fun datingMatchSheet_swipeLeftPasses_swipeRightAsksOut_lightAndDark_font13() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        val p1 = TestFixtures.person(
            id = "date_1",
            name = "Amara Boateng",
            relation = RelationType.FRIEND,
            age = 27,
            relationshipLevel = 72
        ).copy(
            countryCode = "GH",
            occupation = "Doctor",
            crazy = 24,
            stats = Stats(health = 82, happiness = 76, smarts = 84, looks = 79, money = 85_000),
            avatarConfig = avatarForIndex(5)
        )
        val p2 = TestFixtures.person(
            id = "date_2",
            name = "Lucas Meyer",
            relation = RelationType.FRIEND,
            age = 28,
            relationshipLevel = 61
        ).copy(
            countryCode = "DE",
            occupation = "Sound Engineer",
            crazy = 74,
            stats = Stats(health = 76, happiness = 70, smarts = 68, looks = 75, money = 54_000),
            avatarConfig = avatarForIndex(9)
        )

        var darkMode by mutableStateOf(false)
        var chosenProspect by mutableStateOf<Person?>(null)

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalFeedbackManager provides feedback
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        DatingMatchSheet(
                            prospects = listOf(p1, p2),
                            playerCountryCode = "GH",
                            dateFeeLabel = "\$50",
                            onStartDating = { chosenProspect = it },
                            onDismiss = {},
                            playerSmarts = 78,
                            playerLooks = 72
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("Amara Boateng, 27").assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.dating_compat_title)).assertIsDisplayed()
        captureWindowToPng("dating_match_light_f13.png")

        composeRule.runOnUiThread { darkMode = true }
        captureWindowToPng("dating_match_dark_f13.png")

        // Swipe left passes p1 and reveals p2
        composeRule.onNodeWithTag("dating_swipe_card").performTouchInput {
            swipeLeft(startX = centerX + 120f, endX = centerX - 240f)
        }
        composeRule.onNodeWithText("Lucas Meyer, 28").assertIsDisplayed()

        // Swipe right asks out p2
        composeRule.onNodeWithTag("dating_swipe_card").performTouchInput {
            swipeRight(startX = centerX - 120f, endX = centerX + 240f)
        }
        assertEquals("date_2", chosenProspect?.id)
    }
}
