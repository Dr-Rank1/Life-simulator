// app/src/main/java/com/maisha/game/MaishaApplication.kt
package com.maisha.game

import android.app.Application
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.maisha.game.ads.AdManager
import com.maisha.game.data.events.EventRepository
import com.maisha.game.data.content.ContentCacheScheduler
import com.maisha.game.data.content.ContentPrefetcher
import com.maisha.game.data.local.SettingsRepository
import com.maisha.game.data.local.SlotAutosaveCoordinator
import com.maisha.game.feedback.FeedbackManager
import com.maisha.game.notifications.NotificationHelper
import com.maisha.game.notifications.NotificationScheduler
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class MaishaApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var feedbackManager: Lazy<FeedbackManager>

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

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory.get())
            .build()

    override fun onCreate() {
        super.onCreate()

        // Defer SDK, WorkManager, notification channel, and asset preloads off the main thread.
        applicationScope.launch(Dispatchers.IO) {
            runCatching { NotificationHelper.createNotificationChannel(this@MaishaApplication) }
            runCatching { adManager.get().initialize() }
            runCatching { com.google.android.gms.games.PlayGamesSdk.initialize(this@MaishaApplication) }
            runCatching { contentPrefetcher.get().hydrateFromDisk() }
            runCatching {
                val scheduler = contentCacheScheduler.get()
                scheduler.enqueueStartupRefresh()
                scheduler.enqueuePeriodicRefresh()
            }
            val repo = settingsRepository.get()
            if (repo.isNotificationsEnabledNow() &&
                NotificationManagerCompat.from(this@MaishaApplication).areNotificationsEnabled()
            ) {
                runCatching { notificationScheduler.get().scheduleDailyReminder() }
            }
        }

        applicationScope.launch(Dispatchers.Default) {
            runCatching { eventRepository.get().ensureLoaded() }
        }

        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                slotAutosaveCoordinator.get().flushAllPendingAsync()
            }

            override fun onDestroy(owner: LifecycleOwner) {
                feedbackManager.get().release()
            }
        })
    }

    @Suppress("DEPRECATION")
    override fun onTerminate() {
        feedbackManager.get().release()
        super.onTerminate()
    }
}
