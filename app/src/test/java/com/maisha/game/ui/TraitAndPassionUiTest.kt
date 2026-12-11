package com.maisha.game.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.view.View
import android.view.inspector.WindowInspector
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.model.ChildhoodAptitude
import com.maisha.game.data.model.EducationState
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.PassionTier
import com.maisha.game.data.model.SchoolPerson
import com.maisha.game.data.model.SchoolRole
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.data.model.Stats
import com.maisha.game.domain.StartingStatArchetype
import com.maisha.game.domain.TestFixtures
import com.maisha.game.ui.charactercreation.CharacterCreationScreen
import com.maisha.game.ui.charactercreation.CharacterCreationUiState
import com.maisha.game.ui.charactercreation.FamilyCircumstance
import com.maisha.game.ui.components.CharacterDossierSheet
import com.maisha.game.ui.components.PersonDetailSheet
import com.maisha.game.ui.main.CareerScreen
import com.maisha.game.ui.main.LifeUiState
import com.maisha.game.ui.theme.MaishaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xhdpi")
class TraitAndPassionUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var context: Context
    private var hostInitialized = false
    private var activeDarkTheme by mutableStateOf(false)
    private var activeComposable by mutableStateOf<(@Composable () -> Unit)?>(null)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    private fun renderTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
        activeDarkTheme = darkTheme
        activeComposable = content
        if (!hostInitialized) {
            hostInitialized = true
            composeRule.setContent {
                val baseDensity = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(baseDensity.density, fontScale = 1.3f)
                ) {
                    MaishaTheme(darkTheme = activeDarkTheme) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            activeComposable?.invoke()
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun captureAllWindowsToPng(name: String) {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(300L)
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
        val dir = File("build/screenshots/traits_passion").apply { mkdirs() }
        val file = File(dir, name)
        FileOutputStream(file).use { out ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
        assertTrue("Screenshot $name should be non-empty", file.length() > 4096L)
    }

    @Test
    fun creationTraitsReroll_dossierAndPersonTraits_andPassionCard_renderCleanly() {
        var rerollsRemaining by mutableStateOf(1)
        var currentTraits by mutableStateOf(listOf("QUICK_LEARNER", "LUCKY"))

        renderTheme(darkTheme = false) {
            CharacterCreationScreen(
                uiState = CharacterCreationUiState(
                    name = "Kenji Sato",
                    selectedGender = Gender.MALE,
                    selectedCountryCode = "JP",
                    selectedCircumstance = FamilyCircumstance.COMFORTABLE,
                    selectedArchetype = StartingStatArchetype.BALANCED,
                    startingTraits = currentTraits,
                    traitRerollsRemaining = rerollsRemaining
                ),
                filteredCountries = CountryCatalog.all(),
                onNameChange = {},
                onGenderSelected = {},
                onCountrySelected = {},
                onCountrySearchChange = {},
                onRandomName = {},
                onRerollTraits = {
                    if (rerollsRemaining > 0) {
                        rerollsRemaining = 0
                        currentTraits = listOf("SMOOTH_TALKER", "FRUGAL")
                    }
                }
            )
        }
        composeRule.onNodeWithText(context.getString(R.string.label_born_under_traits))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.trait_quick_learner_name))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.btn_reroll_traits))
            .performScrollTo()
            .assertIsDisplayed()
        captureAllWindowsToPng("01_creation_traits_light_360dp_130.png")

        composeRule.onNodeWithText(context.getString(R.string.btn_reroll_traits))
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        assertEquals(0, rerollsRemaining)
        composeRule.onNodeWithText(context.getString(R.string.trait_smooth_talker_name))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.badge_reroll_used))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.btn_reroll_traits))
            .performScrollTo()
            .assertIsNotEnabled()

        renderTheme(darkTheme = true) {
            CharacterCreationScreen(
                uiState = CharacterCreationUiState(
                    name = "Kenji Sato",
                    selectedGender = Gender.MALE,
                    selectedCountryCode = "JP",
                    selectedCircumstance = FamilyCircumstance.COMFORTABLE,
                    selectedArchetype = StartingStatArchetype.BALANCED,
                    startingTraits = currentTraits,
                    traitRerollsRemaining = rerollsRemaining
                ),
                filteredCountries = CountryCatalog.all(),
                onNameChange = {},
                onGenderSelected = {},
                onCountrySelected = {},
                onCountrySearchChange = {},
                onRandomName = {}
            )
        }
        composeRule.onNodeWithText(context.getString(R.string.label_born_under_traits))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.btn_reroll_traits))
            .performScrollTo()
        captureAllWindowsToPng("02_creation_traits_dark_360dp_130.png")

        // Dossier Traits + Passion Mastery
        val dossierChar = TestFixtures.character(
            name = "Nadia Osei",
            age = 26,
            countryCode = "GH",
            stats = Stats(health = 84, happiness = 78, smarts = 88, looks = 72, money = 45_000),
            education = EducationState(
                stage = SchoolStage.GRADUATED,
                childhoodAptitude = ChildhoodAptitude.TECH_TINKERING,
                aptitudeScore = 76
            )
        ).copy(traits = listOf("BOOKWORM", "PERFECTIONIST"))
        assertEquals(PassionTier.VIRTUOSO, dossierChar.education.passion().tier)

        renderTheme(darkTheme = false) {
            CharacterDossierSheet(
                character = dossierChar,
                netWorth = 65_000,
                onDismiss = {}
            )
        }
        composeRule.onNodeWithText(context.getString(R.string.dossier_traits_title))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.trait_bookworm_name))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.passion_tier_virtuoso))
            .performScrollTo()
            .assertIsDisplayed()
        captureAllWindowsToPng("03_dossier_traits_passion_light.png")

        renderTheme(darkTheme = true) {
            CharacterDossierSheet(
                character = dossierChar,
                netWorth = 65_000,
                onDismiss = {}
            )
        }
        composeRule.onNodeWithText(context.getString(R.string.dossier_traits_title))
            .performScrollTo()
            .assertIsDisplayed()
        captureAllWindowsToPng("04_dossier_traits_passion_dark.png")

        // PersonDetailSheet with NPC traits
        val npc = TestFixtures.person(
            id = "friend_1",
            name = "Mateo Silva",
            age = 27,
            relationshipLevel = 80
        ).copy(traits = listOf("LOYAL", "NIGHT_OWL"))

        renderTheme(darkTheme = false) {
            Box(modifier = Modifier.padding(12.dp)) {
                PersonDetailSheet(
                    member = npc,
                    playerCountryCode = "BR",
                    playerMoney = 20_000,
                    playerAge = 26,
                    isMarried = false,
                    relationLabel = "Friend",
                    onInteraction = { _, _ -> },
                    onPropose = {},
                    onBreakUp = {},
                    onHaveChild = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithText(context.getString(R.string.trait_loyal_name)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.trait_night_owl_name)).assertIsDisplayed()
        captureAllWindowsToPng("05_person_traits_light.png")

        // CareerScreen Teen Passion & Craft card
        val teen = TestFixtures.character(
            age = 14,
            education = EducationState(
                stage = SchoolStage.SECONDARY,
                currentGrade = 9,
                gpa = 3.5f,
                childhoodAptitude = ChildhoodAptitude.ARTS_MUSIC,
                aptitudeScore = 48,
                schoolPeople = listOf(SchoolPerson(id = "c1", name = "Amina", role = SchoolRole.CLASSMATE, age = 14))
            )
        )
        renderTheme(darkTheme = false) {
            CareerScreen(
                character = teen,
                eligibleJobs = emptyList(),
                uiState = LifeUiState(character = teen, isLoading = false, tipsLoaded = true),
                snackbarHostState = SnackbarHostState(),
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
        }
        composeRule.onNodeWithText(context.getString(R.string.card_passion_mastery_title))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.passion_tier_dedicated))
            .assertIsDisplayed()
        captureAllWindowsToPng("06_career_passion_light_360dp_130.png")
    }
}
