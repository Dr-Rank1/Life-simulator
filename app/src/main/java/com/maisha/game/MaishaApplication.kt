// app/src/main/java/com/maisha/game/MaishaApplication.kt
package com.maisha.game

import android.app.Application
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.work.HiltWorkerFactory
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.tracing.Trace
import androidx.work.Configuration
import com.maisha.game.ads.AdManager
import com.maisha.game.data.content.ContentCacheScheduler
import com.maisha.game.data.content.ContentPrefetcher
import com.maisha.game.data.events.EventRepository
import com.maisha.game.data.local.SettingsRepository
import com.maisha.game.data.local.SlotAutosaveCoordinator
import com.maisha.game.feedback.AudioDirector
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.notifications.NotificationHelper
import com.maisha.game.notifications.NotificationScheduler
import com.maisha.game.performance.ColdStartTracker
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@HiltAndroidApp
class MaishaApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var feedbackManager: Lazy<FeedbackManager>

    @Inject
    lateinit var audioDirector: Lazy<AudioDirector>

    @Inject
    lateinit var workerFactory: Lazy<HiltWorkerFactory>

    @Inject
    lateinit var notificationScheduler: Lazy<NotificationScheduler>

    @Inject
    lateinit var settingsRepository: Lazy<SettingsRepository>

    @Inject
    lateinit var eventRepository: Lazy<EventRepository>

    @Inject
    lateinit var contentPrefetcher: Lazy<ContentPrefetcher>

    @Inject
    lateinit var contentCacheScheduler: Lazy<ContentCacheScheduler>

    @Inject
    lateinit var adManager: Lazy<AdManager>

    @Inject
    lateinit var slotAutosaveCoordinator: Lazy<SlotAutosaveCoordinator>

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val deferredWarmupStarted = AtomicBoolean(false)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory.get())
            .build()

    override fun onCreate() {
        Trace.beginSection("MaishaAppOnCreate")
        ColdStartTracker.resetAndMarkAppStart()
        try {
            super.onCreate()

            ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
                override fun onStop(owner: LifecycleOwner) {
                    slotAutosaveCoordinator.get().flushAllPendingAsync()
                }

                override fun onDestroy(owner: LifecycleOwner) {
                    audioDirector.get().release()
                    feedbackManager.get().release()
                }
            })
            audioDirector.get().ensureInitialized()
            ColdStartTracker.markAppEnd()
        } finally {
            Trace.endSection()
        }
    }

    /**
     * Runs Play Games, ContentPrefetcher, WorkManager scheduling, event-pack warm-up,
     * notification setup, and Unity Ads initialization strictly AFTER the first interactive frame.
     */
    fun scheduleDeferredStartupWarmup() {
        if (!deferredWarmupStarted.compareAndSet(false, true)) return

        applicationScope.launch(Dispatchers.Default) {
            Trace.beginSection("Startup:DeferredEventsLoad")
            try {
                ColdStartTracker.record(ColdStartTracker.MARKER_DEFERRED_EVENTS_LOAD)
                runCatching { eventRepository.get().ensureLoaded() }
            } finally {
                Trace.endSection()
            }
        }

        applicationScope.launch(Dispatchers.IO) {
            Trace.beginSection("Startup:DeferredNotificationSetup")
            try {
                runCatching { NotificationHelper.createNotificationChannel(this@MaishaApplication) }
                val repo = settingsRepository.get()
                runCatching { repo.incrementAppSessionCount() }
                if (repo.isNotificationsEnabledNow() &&
                    NotificationManagerCompat.from(this@MaishaApplication).areNotificationsEnabled()
                ) {
                    runCatching { notificationScheduler.get().scheduleDailyReminder() }
                }
            } finally {
                Trace.endSection()
            }

            Trace.beginSection("Startup:DeferredPlayGames")
            try {
                ColdStartTracker.record(ColdStartTracker.MARKER_DEFERRED_PLAY_GAMES)
                runCatching { com.google.android.gms.games.PlayGamesSdk.initialize(this@MaishaApplication) }
            } finally {
                Trace.endSection()
            }

            Trace.beginSection("Startup:DeferredContentPrefetcher")
            try {
                ColdStartTracker.record(ColdStartTracker.MARKER_DEFERRED_CONTENT_PREFETCHER)
                runCatching { contentPrefetcher.get().hydrateFromDisk() }
            } finally {
                Trace.endSection()
            }

            Trace.beginSection("Startup:DeferredWorkManager")
            try {
                ColdStartTracker.record(ColdStartTracker.MARKER_DEFERRED_WORK_MANAGER)
                runCatching {
                    val scheduler = contentCacheScheduler.get()
                    scheduler.enqueueStartupRefresh()
                    scheduler.enqueuePeriodicRefresh()
                }
            } finally {
                Trace.endSection()
            }

            delay(AD_INIT_DEFER_MS)
            Trace.beginSection("Startup:DeferredUnityAds")
            try {
                ColdStartTracker.record(ColdStartTracker.MARKER_DEFERRED_UNITY_ADS)
                runCatching {
                    val ads = adManager.get()
                    ads.applyPrivacyPreferencesFromRepo()
                    ads.initialize()
                    ads.preloadInterstitial()
                    ads.preloadRewarded()
                }
            } finally {
                Trace.endSection()
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onTerminate() {
        feedbackManager.get().release()
        super.onTerminate()
    }

    private companion object {
        const val AD_INIT_DEFER_MS = 1_500L
    }
}
