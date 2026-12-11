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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.maisha.game.R
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.EventChoice
import com.maisha.game.data.model.LifeEvent
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.Stats
import com.maisha.game.domain.TestFixtures
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.performance.PerformanceTierSetting
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.main.LifeScreen
import com.maisha.game.ui.main.LifeUiState
import com.maisha.game.ui.settings.SettingsScreen
import com.maisha.game.ui.settings.SettingsUiState
import com.maisha.game.ui.theme.MaishaTheme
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
class LowTierScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun captureAllWindowsToPng(name: String) {
        composeRule.waitForIdle()
        // Advance beyond the Dialog/screen enter transition so final composited surfaces are visible.
        composeRule.mainClock.advanceTimeBy(400L)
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

    private fun sampleCharacter() = TestFixtures.character(
        name = "Amani Sato",
        age = 29,
        countryCode = "JP",
        stats = Stats(money = 42_500, happiness = 78, health = 84, smarts = 76, looks = 71),
        career = CareerState(currentJob = TestFixtures.job(), yearsAtCurrentJob = 4),
        family = listOf(
            TestFixtures.person(
                id = "fam_1",
                name = "Ren Sato",
                relation = RelationType.SPOUSE,
                age = 28,
                relationshipLevel = 88
            ).copy(avatarConfig = AvatarConfig(skinTone = 1, hairStyle = 2, hairColor = 0, outfitColor = 2))
        )
    ).copy(
        eventLog = listOf(
            "── Age 29 ──",
            "Completed sprint project cleanly (+4 Smarts, +\$1,200 Cash)",
            "Visited neighborhood clinic for annual checkup (+3 Health)",
            "── Age 28 ──",
            "Celebrated promotion at the engineering office (+6 Happiness)"
        )
    )

    @Test
    fun captureLowTierLifeScreenScreenshot() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        val character = sampleCharacter()

        composeRule.setContent {
            CompositionLocalProvider(LocalFeedbackManager provides feedback) {
                MaishaTheme(performanceTier = PerformanceTier.LOW) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        TestScreenshotLifeHost(
                            uiState = LifeUiState(
                                character = character,
                                isLoading = false,
                                netWorth = 42_500,
                                tipsLoaded = true
                            )
                        )
                    }
                }
            }
        }
        captureAllWindowsToPng("low_tier_life_screen_360dp.png")
        feedback.release()
    }

    @Test
    fun captureLowTierEventDialogWithSolidScrim() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val feedback = FeedbackManager.forTest(context, flowOf(false), flowOf(false))
        val character = sampleCharacter()
        val event = LifeEvent(
            id = "perf_low_tier_event",
            minAge = 18,
            maxAge = 80,
            text = "Surprise Opportunity: A senior colleague invites you to co-lead a community workshop this weekend.",
            tags = listOf("career", "choice"),
            choices = listOf(
                EventChoice(
                    label = "Lead the workshop (+Smarts)",
                    statEffects = mapOf("money" to 500, "smarts" to 4),
                    resultText = "The workshop went brilliantly."
                ),
                EventChoice(
                    label = "Politely rest instead (+Health)",
                    statEffects = mapOf("health" to 3),
                    resultText = "You stayed home and rested."
                )
            )
        )

        composeRule.setContent {
            CompositionLocalProvider(
                LocalFeedbackManager provides feedback,
                LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.3f)
            ) {
                MaishaTheme(performanceTier = PerformanceTier.LOW) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        TestScreenshotLifeHost(
                            uiState = LifeUiState(
                                character = character,
                                currentEvent = event,
                                isLoading = false,
                                netWorth = 42_500,
                                tipsLoaded = true
                            )
                        )
                    }
                }
            }
        }
        captureAllWindowsToPng("low_tier_event_dialog_font13_360dp.png")
        feedback.release()
    }

    @Test
    fun captureSettingsAppearanceVisualQualityAt360dpFont13() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        composeRule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.3f)
            ) {
                MaishaTheme(performanceTier = PerformanceTier.LOW) {
                    SettingsScreen(
                        uiState = SettingsUiState(
                            performanceTierSetting = PerformanceTierSetting.BATTERY_SAVER,
                            resolvedPerformanceTier = PerformanceTier.LOW
                        ),
                        onBack = {},
                        onSoundChanged = {},
                        onHapticsChanged = {},
                        onNotificationsChanged = {},
                        onLanguageSelected = {},
                        onResetAllDataRequested = {},
                        onConfirmResetAllData = {},
                        onDismissResetConfirm = {},
                        onFlagFallbackChanged = {},
                        onPerformanceTierSelected = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        val activeLow = context.getString(R.string.settings_visual_quality_active_low)
        composeRule.onNodeWithText(activeLow).performScrollTo()
        captureAllWindowsToPng("low_tier_settings_visual_quality_font13_360dp.png")
    }
}

@androidx.compose.runtime.Composable
private fun TestScreenshotLifeHost(uiState: LifeUiState) {
    LifeScreen(
        uiState = uiState,
        onAgeUp = {},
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
        onActionMessageDismissed = {},
        onLifePulseMessageDismissed = {},
        onYearRecapDismissed = {},
        onViewCharacterStats = {},
        onOpenSettings = {},
        onAchievementDialogDismissed = {},
        onCelebrationDismissed = {},
        onStatDeltaFinished = {},
        onFeedbackHandled = {},
        onDismissFamilyDatingTip = {},
        onDismissFamilyDetailTip = {},
        onThrowParty = {}
    )
}
