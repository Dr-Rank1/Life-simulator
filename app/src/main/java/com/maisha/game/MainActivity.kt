// app/src/main/java/com/maisha/game/MainActivity.kt
package com.maisha.game

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import androidx.tracing.Trace
import com.maisha.game.ads.AdManager
import com.maisha.game.data.local.CharacterRepository
import com.maisha.game.data.local.SettingsRepository
import com.maisha.game.data.local.SlotAutosaveCoordinator
import com.maisha.game.feedback.AudioDirector
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.performance.ColdStartTracker
import com.maisha.game.performance.PerformanceTierMonitor
import com.maisha.game.ui.feedback.LocalAudioDirector
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.navigation.MaishaNavHost
import com.maisha.game.ui.navigation.Routes
import com.maisha.game.ui.splash.MaishaSplash
import com.maisha.game.ui.splash.MaishaSunriseSplashOverlay
import com.maisha.game.ui.theme.MaishaTheme
import com.maisha.game.ui.theme.isSystemReducedMotionEnabled
import com.maisha.game.util.LocaleManager
import dagger.hilt.android.AndroidEntryPoint
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var adManager: AdManager

    @Inject
    lateinit var playReviewManager: com.maisha.game.feedback.PlayReviewManager

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var feedbackManager: FeedbackManager

    @Inject
    lateinit var audioDirector: AudioDirector

    @Inject
    lateinit var performanceTierMonitor: PerformanceTierMonitor

    @Inject
    lateinit var characterRepository: CharacterRepository

    @Inject
    lateinit var slotAutosaveCoordinator: SlotAutosaveCoordinator

    @Inject
    lateinit var billingManager: com.maisha.game.billing.BillingManager

    private var deepLinkSlotId by mutableIntStateOf(-1)
    private var systemReducedMotion by mutableStateOf(false)
    private val keepSplashOnScreen = AtomicBoolean(true)
    private val coldStartTraceActive = AtomicBoolean(true)
    private var frameMetricsHandle: PerformanceTierMonitor.FrameMetricsHandle? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        Trace.beginSection(COLD_START_TRACE)
        MaishaSplash.install(this, keepSplashOnScreen)
        deepLinkSlotId = intent?.getIntExtra(EXTRA_DEEP_LINK_SLOT_ID, -1) ?: -1
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        enableEdgeToEdge()

        var appReady by mutableStateOf(false)
        var startDestination by mutableStateOf(Routes.SLOT_PICKER)

        lifecycleScope.launch {
            val savedLang = withContext(Dispatchers.IO) {
                settingsRepository.getLanguageSnapshot()
            }
            LocaleManager.applyLocale(savedLang)

            val onboardingComplete = withContext(Dispatchers.IO) {
                settingsRepository.hasCompletedOnboardingSnapshot()
            }

            // Hold splash only until the 3 save slots are readable (no event JSON parse or ad SDK wait).
            if (onboardingComplete) {
                withContext(Dispatchers.IO) {
                    characterRepository.getAllSlots().first()
                }
            }

            startDestination = if (onboardingComplete) {
                Routes.SLOT_PICKER
            } else {
                Routes.ONBOARDING
            }
            keepSplashOnScreen.set(false)
            appReady = true
        }

        setContent {
            if (!appReady) return@setContent
            val performanceTier by performanceTierMonitor.resolvedTier.collectAsStateWithLifecycle()
            val reduceMotionPref by settingsRepository.reduceMotion.collectAsStateWithLifecycle(initialValue = false)
            val gyroParallaxPref by settingsRepository.gyroParallaxEnabled.collectAsStateWithLifecycle(initialValue = false)
            val textScaleMultiplier by settingsRepository.textScaleMultiplier.collectAsStateWithLifecycle(initialValue = 1.0f)
            val isDark = isSystemInDarkTheme()
            var showSunriseSplash by rememberSaveable {
                mutableStateOf(deepLinkSlotId < 0)
            }
            MaishaTheme(
                darkTheme = isDark,
                performanceTier = performanceTier,
                reducedMotion = reduceMotionPref || systemReducedMotion,
                textScaleMultiplier = textScaleMultiplier,
                gyroParallaxEnabled = gyroParallaxPref
            ) {
                CompositionLocalProvider(
                    LocalFeedbackManager provides feedbackManager,
                    LocalAudioDirector provides audioDirector
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        MaishaApp(
                            adManager = adManager,
                            playReviewManager = playReviewManager,
                            startDestination = startDestination,
                            deepLinkSlotId = deepLinkSlotId.takeIf { it >= 0 }
                        )
                        if (showSunriseSplash) {
                            MaishaSunriseSplashOverlay(
                                onFinished = { showSunriseSplash = false }
                            )
                        }
                    }
                    SideEffect {
                        if (coldStartTraceActive.compareAndSet(true, false)) {
                            Trace.endSection()
                            ColdStartTracker.markFirstInteractiveFrame()
                            (application as? MaishaApplication)?.scheduleDeferredStartupWarmup()
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkSlotId = intent.getIntExtra(EXTRA_DEEP_LINK_SLOT_ID, -1)
    }

    override fun onStart() {
        super.onStart()
        if (frameMetricsHandle == null) {
            frameMetricsHandle = performanceTierMonitor.attachFrameMetrics(window)
        }
    }

    override fun onStop() {
        frameMetricsHandle?.detach()
        frameMetricsHandle = null
        slotAutosaveCoordinator.flushAllPendingBlocking()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        systemReducedMotion = isSystemReducedMotionEnabled(this)
        audioDirector.refreshDeviceRingerState()
        billingManager.refreshPurchases()
        lifecycleScope.launch {
            settingsRepository.updateLastOpenedTimestamp()
        }
    }

    companion object {
        const val EXTRA_DEEP_LINK_SLOT_ID = "deep_link_slot_id"
        private const val COLD_START_TRACE = "MaishaColdStart"
    }
}

@Composable
private fun MaishaApp(
    adManager: AdManager,
    playReviewManager: com.maisha.game.feedback.PlayReviewManager,
    startDestination: String,
    deepLinkSlotId: Int?
) {
    val navController = rememberNavController()
    MaishaNavHost(
        navController = navController,
        startDestination = startDestination,
        adManager = adManager,
        playReviewManager = playReviewManager,
        deepLinkSlotId = deepLinkSlotId
    )
}
