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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.content.FallbackCarMakeCatalog
import com.maisha.game.data.content.FallbackStreetCatalog
import com.maisha.game.data.model.AncestryEntry
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.CampaignAgenda
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.CareerTrack
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.ClubRank
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.FameTier
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.PoliticalOffice
import com.maisha.game.data.model.PoliticalState
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.RelationshipStage
import com.maisha.game.data.model.SchoolClub
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.SocialMediaState
import com.maisha.game.data.model.Stats
import com.maisha.game.data.model.WorkplacePerson
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.HealthEngine
import com.maisha.game.domain.PoliticsEngine
import com.maisha.game.domain.RelocationEngine
import com.maisha.game.domain.TestFixtures
import com.maisha.game.domain.WorldEngine
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.main.CareerScreen
import com.maisha.game.ui.main.LifeUiState
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.Tone
import java.io.File
import java.io.FileOutputStream
import kotlin.system.measureNanoTime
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
class PeopleAndCareerVisualsV2Test {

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
        val dir = File("build/screenshots/people_career_v2")
        if (!dir.exists()) dir.mkdirs()
        val bmp = captureWindowBitmap(advanceMs)
        FileOutputStream(File(dir, fileName)).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
        }
    }

    private fun avatar(i: Int) = AvatarConfig.DEFAULT.copy(
        skinTone = i % AvatarConfig.SKIN_TONE_COUNT,
        hairStyle = i % 6,
        hairColor = i % 5
    )

    private fun sixGenDynastyCharacter(): Character {
        val ancestors = listOf(
            AncestryEntry(generationNumber = 1, characterName = "Kofi Senior", countryCode = "GH", ageAtDeath = 82, cause = "Peaceful"),
            AncestryEntry(generationNumber = 2, characterName = "Abena Mensah", countryCode = "GH", ageAtDeath = 79, cause = "Natural"),
            AncestryEntry(generationNumber = 3, characterName = "Kwame Mensah", countryCode = "GH", ageAtDeath = 74, cause = "Natural")
        )
        val family = buildList {
            add(Person(id = "mom", name = "Ama Boateng", relation = RelationType.MOTHER, gender = Gender.FEMALE, age = 71, alive = false, relationshipLevel = 84, countryCode = "GH", avatarConfig = avatar(0)))
            add(Person(id = "dad", name = "Yaw Mensah", relation = RelationType.FATHER, gender = Gender.MALE, age = 73, alive = true, relationshipLevel = 76, countryCode = "GH", avatarConfig = avatar(1)))
            add(Person(id = "spouse_1", name = "Zuri Osei", relation = RelationType.SPOUSE, gender = Gender.FEMALE, age = 42, alive = true, isMarried = true, relationshipLevel = 92, crazy = 22, countryCode = "GH", occupation = "Architect", avatarConfig = avatar(2)))
            add(Person(id = "child_heir", name = "Nana Mensah", relation = RelationType.CHILD, gender = Gender.FEMALE, age = 22, alive = true, relationshipLevel = 88, countryCode = "GH", avatarConfig = avatar(3)))
            repeat(6) { idx ->
                add(Person(id = "sib_$idx", name = "Sib $idx", relation = RelationType.SIBLING, gender = Gender.MALE, age = 36 + idx, alive = idx != 2, relationshipLevel = 45 + idx * 7, avatarConfig = avatar(idx + 4)))
            }
            repeat(8) { idx ->
                add(Person(id = "ch_$idx", name = "Child $idx", relation = RelationType.CHILD, gender = Gender.MALE, age = 10 + idx, alive = true, relationshipLevel = 60 + idx * 4, avatarConfig = avatar(idx + 2)))
            }
            repeat(6) { idx ->
                add(Person(id = "gc_$idx", name = "Grand $idx", relation = RelationType.GRANDCHILD, gender = Gender.FEMALE, age = 2 + idx, alive = true, relationshipLevel = 75 + idx * 3, avatarConfig = avatar(idx + 1)))
            }
            repeat(8) { idx ->
                add(Person(id = "fr_$idx", name = "Circle $idx", relation = if (idx == 0) RelationType.BEST_FRIEND else RelationType.FRIEND, gender = Gender.FEMALE, age = 38 + idx, alive = true, relationshipLevel = 55 + idx * 5, avatarConfig = avatar(idx)))
            }
        }
        return TestFixtures.character(
            name = "Kojo Mensah IV",
            age = 44,
            countryCode = "GH",
            stats = Stats(health = 82, happiness = 80, smarts = 79, looks = 74, money = 240_000),
            generationNumber = 5,
            family = family
        ).copy(
            will = mapOf("child_heir" to 100),
            ancestryHistory = ancestors
        )
    }

    @Test
    fun familyTree_smallAnd6GenTrees_lightAndDark_lowTierAndMinimap() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        val smallChar = TestFixtures.character(
            name = "Maya Karanja",
            age = 33,
            countryCode = "KE",
            family = listOf(
                Person(id = "mom_s", name = "Grace Wanjiru", relation = RelationType.MOTHER, gender = Gender.FEMALE, age = 64, alive = false, relationshipLevel = 88, avatarConfig = avatar(1)),
                Person(id = "sp_s", name = "David Kamau", relation = RelationType.SPOUSE, gender = Gender.MALE, age = 34, alive = true, isMarried = true, relationshipLevel = 91, avatarConfig = avatar(2)),
                Person(id = "ch_heir_s", name = "Amani Kamau", relation = RelationType.CHILD, gender = Gender.FEMALE, age = 9, alive = true, relationshipLevel = 94, avatarConfig = avatar(3))
            )
        ).copy(will = mapOf("ch_heir_s" to 100))
        val dynastyChar = sixGenDynastyCharacter()

        var useLarge by mutableStateOf(false)
        var darkMode by mutableStateOf(false)
        var perfTier by mutableStateOf(PerformanceTier.HIGH)
        var reducedMotion by mutableStateOf(false)

        composeRule.setContent {
            CompositionLocalProvider(
                LocalFeedbackManager provides feedback,
                LocalPerformanceTier provides perfTier,
                LocalReducedMotion provides reducedMotion
            ) {
                MaishaTheme(darkTheme = darkMode) {
                    val activeChar = if (useLarge) dynastyChar else smallChar
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaishaKitTheme.tokens.canvas)
                            .padding(12.dp)
                    ) {
                        FamilyTreeCanvas(
                            character = activeChar,
                            people = activeChar.family,
                            onMemberClick = {}
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("family_tree_viewport").assertIsDisplayed()
        captureToPng("tree_small_light.png", advanceMs = 650L)
        composeRule.runOnUiThread { darkMode = true }
        captureToPng("tree_small_dark.png", advanceMs = 150L)

        // Switch to 6-gen 35-node tree on LOW tier + ReduceMotion
        val layoutNs = measureNanoTime {
            composeRule.runOnUiThread {
                useLarge = true
                darkMode = false
                perfTier = PerformanceTier.LOW
                reducedMotion = true
            }
            composeRule.waitForIdle()
        }
        assertTrue("30+ node LOW-tier tree exceeded generous render window (${layoutNs / 1_000_000}ms)", layoutNs < 2_500_000_000L)
        composeRule.onNodeWithTag("family_tree_viewport").assertIsDisplayed()
        composeRule.onNodeWithTag("family_tree_minimap").assertIsDisplayed()
        captureToPng("tree_6gen_low_light.png", advanceMs = 100L)

        composeRule.onNodeWithText(context.getString(R.string.family_tree_fit_btn)).performClick()
        composeRule.runOnUiThread { darkMode = true }
        captureToPng("tree_6gen_low_fit_dark.png", advanceMs = 100L)
    }

    @Test
    fun relationshipCardsAndDatingMatch_dualRingFlameStickersAndSparkles_lightAndDark() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        val warmPartner = Person(
            id = "partner_high",
            name = "Nadia Okafor",
            relation = RelationType.SPOUSE,
            gender = Gender.FEMALE,
            age = 29,
            isMarried = true,
            stage = RelationshipStage.MARRIED,
            relationshipLevel = 92,
            crazy = 24,
            occupation = "Biomedical Engineer",
            countryCode = "NG",
            stats = Stats(health = 85, happiness = 88, smarts = 82, looks = 84, money = 75_000),
            avatarConfig = avatar(2)
        )
        val dramaticRival = Person(
            id = "rival_spicy",
            name = "Dante Bello",
            relation = RelationType.ENEMY,
            gender = Gender.MALE,
            age = 31,
            relationshipLevel = 18,
            crazy = 88,
            occupation = "Club Promoter",
            countryCode = "BR",
            stats = Stats(health = 70, happiness = 42, smarts = 60, looks = 78, money = 32_000),
            avatarConfig = avatar(4)
        )
        val prospect = warmPartner.copy(id = "prospect_high", relation = RelationType.FRIEND, isMarried = false, relationshipLevel = 88, crazy = 18)

        var darkMode by mutableStateOf(false)
        var showDating by mutableStateOf(false)

        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(darkTheme = darkMode) {
                    val tokens = MaishaKitTheme.tokens
                    if (!showDating) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(tokens.canvas)
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PersonCard(
                                person = warmPartner,
                                relationLabel = context.getString(R.string.relation_spouse),
                                onClick = {},
                                playerCountryCode = "NG"
                            )
                            PersonCard(
                                person = dramaticRival,
                                relationLabel = context.getString(R.string.relation_enemy),
                                onClick = {},
                                playerCountryCode = "NG"
                            )
                            PersonDetailSheet(
                                member = warmPartner,
                                playerCountryCode = "NG",
                                playerMoney = 90_000,
                                playerAge = 30,
                                isIncarcerated = false,
                                isMarried = true,
                                relationLabel = context.getString(R.string.relation_spouse),
                                onInteraction = { _, _ -> },
                                onPropose = {},
                                onBreakUp = {},
                                onHaveChild = {}
                            )
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize().background(tokens.canvas)) {
                            DatingMatchSheet(
                                prospects = listOf(prospect),
                                playerCountryCode = "NG",
                                dateFeeLabel = "₦12,000",
                                onStartDating = {},
                                onDismiss = {},
                                playerSmarts = 80,
                                playerLooks = 82
                            )
                        }
                    }
                }
            }
        }

        captureToPng("relationships_cards_light.png", advanceMs = 250L)
        composeRule.runOnUiThread { darkMode = true }
        captureToPng("relationships_cards_dark.png", advanceMs = 150L)

        composeRule.runOnUiThread {
            showDating = true
            darkMode = false
        }
        captureToPng("dating_match_plate_light.png", advanceMs = 550L)
        composeRule.runOnUiThread { darkMode = true }
        captureToPng("dating_match_plate_dark.png", advanceMs = 250L)
    }

    @Test
    fun careerRoadPromotedAndFired_schoolAndUniversityPaths_orgChartAndClub_lightAndDark() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        val execJob = Job(
            id = "software_dev",
            title = "VP Engineering",
            minEducation = SchoolStage.UNIVERSITY,
            baseSalary = 265_000,
            level = 5,
            performanceScore = 92
        )
        val promotedChar = TestFixtures.character(
            name = "Leo Mensah",
            age = 36,
            countryCode = "US",
            stats = Stats(health = 84, happiness = 82, smarts = 90, looks = 72, money = 310_000),
            education = EducationState(stage = SchoolStage.GRADUATED),
            career = CareerState(
                currentJob = execJob,
                companyName = "Acacia Cloud Systems",
                performance = 92f,
                stress = 34f,
                yearsAtCurrentJob = 4,
                promotionsEarned = 3
            )
        )
        val firedChar = TestFixtures.character(
            name = "Leo Mensah",
            age = 37,
            countryCode = "US",
            stats = Stats(health = 70, happiness = 42, smarts = 90, looks = 72, money = 18_000),
            education = EducationState(stage = SchoolStage.GRADUATED),
            career = CareerState(
                currentJob = null,
                jobHistory = listOf("VP Engineering"),
                performance = 18f,
                stress = 85f,
                onPip = true
            )
        )
        val orgRoster = listOf(
            WorkplacePerson(id = "sup_1", name = "Claire Vance", role = "CTO", relationshipLevel = 76, isSupervisor = true, avatarConfig = avatar(0)),
            WorkplacePerson(id = "men_1", name = "Kenji Mori", role = "Principal", relationshipLevel = 84, isMentor = true, avatarConfig = avatar(1)),
            WorkplacePerson(id = "riv_1", name = "Victor Stone", role = "Director", relationshipLevel = 22, isRival = true, avatarConfig = avatar(2)),
            WorkplacePerson(id = "cow_1", name = "Amara Obi", role = "Staff Eng", relationshipLevel = 68, avatarConfig = avatar(3))
        )

        var mode by mutableIntStateOf(0) // 0 = promoted + school/uni paths + club, 1 = fired CareerScreen, 2 = org chart
        var darkMode by mutableStateOf(false)

        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(darkTheme = darkMode) {
                    val tokens = MaishaKitTheme.tokens
                    when (mode) {
                        0 -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(tokens.canvas)
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CareerHeroCard(
                                    character = promotedChar,
                                    job = execJob,
                                    promoReady = true
                                )
                                SchoolStagePath(
                                    stage = SchoolStage.PRIMARY,
                                    currentGrade = 6,
                                    countryCode = "KE",
                                    kcpePassed = false,
                                    kcseGrade = null
                                )
                                SchoolStagePath(
                                    stage = SchoolStage.UNIVERSITY,
                                    currentGrade = 3,
                                    countryCode = "KE",
                                    kcpePassed = true,
                                    kcseGrade = "A-"
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    ClubShieldBadge(
                                        clubName = "Debate Society",
                                        tone = Tone.WARNING,
                                        categorySeed = SchoolClub.DEBATE.ordinal,
                                        size = 36.dp
                                    )
                                    VarsityJacketPatch(letter = "D", size = 38.dp)
                                }
                            }
                        }
                        1 -> {
                            val snackHost = remember { SnackbarHostState() }
                            Box(modifier = Modifier.fillMaxSize()) {
                                CareerScreen(
                                    character = firedChar,
                                    eligibleJobs = listOf(execJob.copy(level = 2, title = "Software Developer", baseSalary = 98_000)),
                                    uiState = LifeUiState(
                                        character = firedChar,
                                        isLoading = false,
                                        careerMessage = "You were terminated from Acacia Cloud Systems after missing targets.",
                                        tipsLoaded = true
                                    ),
                                    snackbarHostState = snackHost,
                                    onApplyForJob = {},
                                    onQuitJob = {},
                                    onRetire = {},
                                    retirementPensionEstimate = 0,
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
                                SnackbarHost(
                                    hostState = snackHost,
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }
                        }
                        else -> {
                            Box(modifier = Modifier.fillMaxSize().background(tokens.canvas)) {
                                WorkplaceRosterSheet(
                                    character = promotedChar,
                                    roster = orgRoster,
                                    onWorkplaceAction = { _, _ -> },
                                    onDismiss = {}
                                )
                            }
                        }
                    }
                }
            }
        }

        captureToPng("career_promoted_paths_light.png", advanceMs = 600L)
        composeRule.runOnUiThread { darkMode = true }
        captureToPng("career_promoted_paths_dark.png", advanceMs = 200L)

        composeRule.runOnUiThread {
            mode = 1
            darkMode = false
        }
        composeRule.onAllNodesWithText("terminated", substring = true).onFirst().assertIsDisplayed()
        captureToPng("career_fired_light.png", advanceMs = 250L)
        composeRule.runOnUiThread { darkMode = true }
        captureToPng("career_fired_dark.png", advanceMs = 200L)

        composeRule.runOnUiThread {
            mode = 2
            darkMode = false
        }
        composeRule.onNodeWithText("Claire Vance").assertIsDisplayed()
        captureToPng("career_org_deskprops_light.png", advanceMs = 250L)
        composeRule.runOnUiThread { darkMode = true }
        captureToPng("career_org_deskprops_dark.png", advanceMs = 200L)
    }

    @Test
    fun politicsAndFameBoards_font13Narrow360dp_noOverlapOrClip_lightAndDark() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        val finance = FinanceEngine(FallbackCarMakeCatalog, FallbackStreetCatalog, WorldEngine())
        val politicsEngine = PoliticsEngine(finance)
        val careerEngine = CareerEngine(HealthEngine(), RelocationEngine())

        val politicianAndCreator = TestFixtures.character(
            name = "Zola Ndlovu",
            age = 38,
            countryCode = "ZA",
            stats = Stats(health = 84, happiness = 78, smarts = 86, looks = 80, money = 950_000),
            education = EducationState(stage = SchoolStage.GRADUATED),
            career = CareerState(fame = 74, careerTrack = CareerTrack.ENTERTAINMENT, trackLevel = 2, endorsementActive = true, endorsementPayoutPerYear = 45_000),
            socialMedia = SocialMediaState(
                hasAccount = true,
                followers = 420_000,
                isVerified = true,
                fameTier = FameTier.NATIONAL,
                reputation = 88,
                creatorBurnout = 82,
                dramaActive = true,
                scandalMessage = "Viral livestream clip sparked debate."
            ),
            politics = PoliticalState(
                currentOffice = PoliticalOffice.GOVERNOR,
                approvalRating = 62,
                yearsInOffice = 2,
                termYearsLeft = 2,
                termsServed = 1
            )
        )

        var darkMode by mutableStateOf(false)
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
                        PoliticalCampaignBoard(
                            character = politicianAndCreator,
                            politicsEngine = politicsEngine,
                            onStartCampaign = { _, _, _ -> },
                            onHoldRally = {},
                            onFundraise = {},
                            onCastBallots = {},
                            onStateAddress = {},
                            onSignatureReform = {},
                            onHandleScandal = {},
                            onResignOffice = {},
                            onPassTaxPolicy = {}
                        )
                        PoliticalCampaignBoard(
                            character = politicianAndCreator.copy(
                                politics = PoliticalState(
                                    campaignActiveFor = null,
                                    currentOffice = null,
                                    approvalRating = 55
                                )
                            ),
                            politicsEngine = politicsEngine,
                            onStartCampaign = { _, _, _ -> },
                            onHoldRally = {},
                            onFundraise = {},
                            onCastBallots = {},
                            onStateAddress = {},
                            onSignatureReform = {},
                            onHandleScandal = {},
                            onResignOffice = {},
                            onPassTaxPolicy = {}
                        )
                        FameSocialMediaBoard(
                            character = politicianAndCreator,
                            careerEngine = careerEngine,
                            onCreateAccount = {},
                            onPostContent = {},
                            onBrandSponsorship = {},
                            onCreatorCollab = {},
                            onDigitalDetox = {},
                            onMonetizeAds = {},
                            onHandleDrama = {},
                            onTrainTalent = {},
                            onSignEndorsement = {},
                            onDropEndorsement = {},
                            onLeaveCareerTrack = {},
                            onStartCareerTrack = {},
                            onPracticeCareerTrack = {}
                        )
                    }
                }
            }
        }

        // Assert wrapped chips fit cleanly within 360dp width at 1.3x fontScale
        val mayorBounds = composeRule.onAllNodesWithText("Governor", substring = true).onFirst().getUnclippedBoundsInRoot()
        assertTrue("Expected Governor label within 360dp viewport, got right=${mayorBounds.right}", mayorBounds.right <= 360.dp)
        captureToPng("politics_fame_f13_light.png", advanceMs = 200L)

        composeRule.onAllNodesWithText("Platform", substring = true).onFirst().performScrollTo()
        composeRule.runOnUiThread { darkMode = true }
        captureToPng("politics_fame_f13_dark.png", advanceMs = 200L)
    }
}
