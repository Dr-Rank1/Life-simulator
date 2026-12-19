package com.maisha.game.ui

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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.PersonalFinanceState
import com.maisha.game.data.model.Pet
import com.maisha.game.data.model.PetSpecies
import com.maisha.game.data.model.PoliticalOffice
import com.maisha.game.data.model.PoliticalState
import com.maisha.game.data.model.SocialMediaState
import com.maisha.game.data.model.Stats
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.HealthEngine
import com.maisha.game.domain.PoliticsEngine
import com.maisha.game.domain.RelocationEngine
import com.maisha.game.domain.TestFixtures
import com.maisha.game.domain.WeeklyChallengeEngine
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.ui.avatar.AvatarPickerScreen
import com.maisha.game.ui.charactercreation.CharacterCreationUiState
import com.maisha.game.ui.charactercreation.StatsCustomizationScreen
import com.maisha.game.ui.components.CountryFinanceSheet
import com.maisha.game.ui.components.DynastyVaultStoreSheet
import com.maisha.game.ui.components.FameSocialMediaBoard
import com.maisha.game.ui.components.PetDetailSheet
import com.maisha.game.ui.components.PoliticalCampaignBoard
import com.maisha.game.ui.components.RemittanceSheet
import com.maisha.game.ui.components.WeeklyChallengeSheet
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.kit.SheetScaffoldContent
import com.maisha.game.ui.main.PhilanthropyGoalsSheet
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

/**
 * Prompt 28 Richness Audit capture test for previously uncaptured sheets and secondary screens.
 * Pure test-source harness (zero changes to app UI production code).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xhdpi")
class RichnessAuditScreenshotTest {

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

        val dir = File("build/screenshots/richness_audit").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
        }
        assertTrue("Screenshot $fileName should be non-empty", file.length() > 4096L)
    }

    private fun fixtureCharacter(): Character = TestFixtures.character(
        name = "Amani Mwangi",
        age = 33,
        countryCode = "GB",
        stats = Stats(health = 82, happiness = 78, smarts = 86, looks = 74, money = 145_000),
        career = CareerState(currentJob = TestFixtures.job(), energyLevel = 76)
    ).copy(
        birthCountryCode = "KE",
        avatarConfig = AvatarConfig.DEFAULT,
        finance = PersonalFinanceState(countryInstrumentBalance = 68_000),
        socialMedia = SocialMediaState(hasAccount = true, followers = 18_400),
        politics = PoliticalState(campaignActiveFor = PoliticalOffice.MAYOR)
    )

    @Test
    fun uncapturedSheetsAndScreens_captureInLightAndDark_360dp_font13() {
        val context = appContext()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        val character = fixtureCharacter()
        val politicsEngine = PoliticsEngine(FinanceEngine())
        val careerEngine = CareerEngine(HealthEngine(), RelocationEngine())
        val weeklyEngine = WeeklyChallengeEngine()
        val weeklyProgress = weeklyEngine.evaluateProgress(
            character = character,
            challenge = weeklyEngine.currentChallenge(1_700_000_000_000L),
            nowMillis = 1_700_000_000_000L
        )
        val pet = Pet(
            id = "pet_simba",
            name = "Simba",
            species = PetSpecies.DOG,
            age = 4,
            health = 88,
            relationshipLevel = 84
        )
        val creationState = CharacterCreationUiState(
            name = "Zuri Kariuki",
            selectedGender = Gender.FEMALE,
            selectedCountryCode = "KE"
        )

        var activeTarget by mutableStateOf("country_finance")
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
                            .background(tokens.canvas)
                    ) {
                        when (activeTarget) {
                            "country_finance" -> CountryFinanceSheet(
                                character = character,
                                onDeposit = {},
                                onWithdraw = {},
                                onDismiss = {}
                            )

                            "remittance" -> RemittanceSheet(
                                character = character,
                                onSendRemittance = {},
                                onDismiss = {}
                            )

                            "weekly_challenge" -> WeeklyChallengeSheet(
                                progress = weeklyProgress,
                                countryCode = character.countryCode,
                                onClaim = {},
                                onDismiss = {}
                            )

                            "dynasty_vault" -> DynastyVaultStoreSheet(
                                character = character,
                                billingProducts = emptyMap(),
                                isBillingConnected = false,
                                isBillingAvailable = false,
                                isAdFree = false,
                                isCreatorPass = false,
                                onPurchaseProduct = {},
                                onDismiss = {}
                            )

                            "philanthropy" -> PhilanthropyGoalsSheet(
                                character = character,
                                showPhilanthropy = true,
                                showBucketList = true,
                                donationAmounts = listOf(1_000, 5_000, 25_000),
                                yearQuests = emptyList(),
                                onVolunteer = {},
                                onDonate = {},
                                onAdoptBucketGoal = {},
                                onDismiss = {}
                            )

                            "pet_detail" -> Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(tokens.surface)
                            ) {
                                PetDetailSheet(
                                    pet = pet,
                                    speciesLabel = "Dog",
                                    playerCountryCode = character.countryCode,
                                    playerMoney = character.stats.money,
                                    feedCost = 500,
                                    vetCost = 2_500,
                                    onCare = {},
                                    onDismiss = {}
                                )
                            }

                            "politics" -> Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(tokens.surface)
                            ) {
                                SheetScaffoldContent(
                                    title = "Politics & Office",
                                    subtitle = "Campaign in progress",
                                    leadingIcon = AppIcons.forActionCategory(ActionCategoryIcon.PHILANTHROPY),
                                    tone = Tone.BRAND,
                                    onDismiss = {}
                                ) {
                                    PoliticalCampaignBoard(
                                        character = character,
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
                                }
                            }

                            "fame_social" -> Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(tokens.surface)
                            ) {
                                SheetScaffoldContent(
                                    title = "Fame & Social Media",
                                    subtitle = "18,400 followers",
                                    leadingIcon = AppIcons.forActionCategory(ActionCategoryIcon.SIDE_HUSTLES),
                                    tone = Tone.WARM,
                                    onDismiss = {}
                                ) {
                                    FameSocialMediaBoard(
                                        character = character,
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

                            "stats_custom" -> StatsCustomizationScreen(
                                uiState = creationState,
                                onStatsChange = {},
                                onStartLife = {}
                            )

                            else -> AvatarPickerScreen(
                                avatarConfig = AvatarConfig.DEFAULT,
                                gender = Gender.FEMALE,
                                isSaving = false,
                                onAvatarChange = {},
                                onContinueToStats = {}
                            )
                        }
                    }
                }
            }
        }

        val targets = listOf(
            "country_finance",
            "remittance",
            "weekly_challenge",
            "dynasty_vault",
            "philanthropy",
            "pet_detail",
            "politics",
            "fame_social",
            "stats_custom",
            "avatar_picker"
        )

        for (target in targets) {
            composeRule.runOnUiThread {
                activeTarget = target
                darkMode = false
            }
            captureWindowToPng("audit_${target}_light.png")

            composeRule.runOnUiThread { darkMode = true }
            captureWindowToPng("audit_${target}_dark.png")
        }
    }
}
