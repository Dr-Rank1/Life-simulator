package com.maisha.game.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.MainThread
import com.maisha.game.BuildConfig
import com.maisha.game.data.local.SettingsRepository
import com.unity3d.ads.AdExpiredListener
import com.unity3d.ads.InitializationConfiguration
import com.unity3d.ads.InitializationListener
import com.unity3d.ads.InterstitialAd
import com.unity3d.ads.InterstitialShowListener
import com.unity3d.ads.LoadConfiguration
import com.unity3d.ads.LoadListener
import com.unity3d.ads.LogLevel
import com.unity3d.ads.RewardedAd
import com.unity3d.ads.RewardedShowListener
import com.unity3d.ads.ShowConfiguration
import com.unity3d.ads.ShowFinishState
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsError
import com.unity3d.ads.metadata.MetaData
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

typealias AdDismissAction = () -> Unit
typealias AdRewardAction = () -> Unit

@Singleton
class AdManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _isInitializedFlow = MutableStateFlow(false)
    val isInitializedFlow: StateFlow<Boolean> = _isInitializedFlow.asStateFlow()

    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null

    private var isInitializing = false
    private var isLoadingInterstitial = false
    private var isLoadingRewarded = false
    private var pendingInterstitialPreload = false
    private var pendingRewardedPreload = false

    @Volatile
    private var isAdFree: Boolean = false

    @Volatile
    private var personalizedAdsConsent: Boolean = false

    @Volatile
    private var underAgeAdRestricted: Boolean = false

    init {
        scope.launch {
            settingsRepository.isAdFree.collect { isAdFree = it }
        }
        scope.launch {
            settingsRepository.adPersonalizationConsent.collect { consent ->
                personalizedAdsConsent = consent
                applyPrivacyMetadata(consent, underAgeAdRestricted)
            }
        }
        scope.launch {
            settingsRepository.underAgeAdRestricted.collect { restricted ->
                underAgeAdRestricted = restricted
                applyPrivacyMetadata(personalizedAdsConsent, restricted)
            }
        }
    }

    /** Loads persisted EEA/UK consent & age flags and commits Unity Ads metadata pre-init. */
    suspend fun applyPrivacyPreferencesFromRepo() {
        val (consent, restricted) = settingsRepository.privacyPreferencesSnapshot()
        personalizedAdsConsent = consent
        underAgeAdRestricted = restricted
        applyPrivacyMetadata(consent, restricted)
    }

    /**
     * Propagates GDPR / EEA-UK consent and child/under-age non-behavioral signals
     * into Unity Ads before initialization and on runtime preference changes.
     */
    fun applyPrivacyMetadata(personalizedConsent: Boolean, underAgeRestricted: Boolean) {
        val allowBehavioral = personalizedConsent && !underAgeRestricted
        runCatching {
            UnityAds.userConsent = allowBehavioral
            UnityAds.nonBehavioral = !allowBehavioral
            MetaData(context).apply {
                set("gdpr.consent", allowBehavioral)
                set("privacy.consent", allowBehavioral)
                set("user.nonbehavioral", !allowBehavioral)
                set("privacy.useroveragelimit", !underAgeRestricted)
                commit()
            }
        }
    }

    /**
     * Initializes the Unity Ads SDK idempotently using [AdUnitConfig.GAME_ID]
     * and dispatches any queued ad preloads once ready.
     */
    fun initialize() {
        if (!AdUnitConfig.areAdsGloballyEnabled || _isInitializedFlow.value || isInitializing) return
        isInitializing = true
        applyPrivacyMetadata(personalizedAdsConsent, underAgeAdRestricted)

        val config = runCatching {
            InitializationConfiguration.Builder(AdUnitConfig.GAME_ID)
                .withTestMode(AdUnitConfig.usingTestAds)
                .withLogLevel(if (BuildConfig.DEBUG) LogLevel.DEBUG else LogLevel.ERROR)
                .build()
        }.getOrElse { error ->
            isInitializing = false
            Log.w(TAG, "Unable to build Unity Ads configuration: ${error.message}")
            return
        }

        val started = runCatching {
            UnityAds.initialize(
                config,
                InitializationListener { error ->
                    postToMain {
                        isInitializing = false
                        if (error == null) {
                            _isInitializedFlow.value = true
                            if (pendingInterstitialPreload) {
                                pendingInterstitialPreload = false
                                preloadInterstitial()
                            }
                            if (pendingRewardedPreload) {
                                pendingRewardedPreload = false
                                preloadRewarded()
                            }
                        } else {
                            Log.w(
                                TAG,
                                "Unity Ads initialization failed (${error.code}): ${error.message}"
                            )
                        }
                    }
                }
            )
        }
        if (started.isFailure) {
            isInitializing = false
            Log.w(TAG, "Unity Ads initialization call failed: ${started.exceptionOrNull()?.message}")
        }
    }

    @MainThread
    fun preloadInterstitial() {
        if (isAdFree || !AdUnitConfig.isInterstitialEnabled || interstitialAd != null || isLoadingInterstitial) {
            return
        }
        if (!_isInitializedFlow.value) {
            pendingInterstitialPreload = true
            initialize()
            return
        }

        isLoadingInterstitial = true
        val loadConfig = LoadConfiguration.Builder(AdUnitConfig.INTERSTITIAL).build()
        val dispatched = runCatching {
            InterstitialAd.load(
                loadConfig,
                LoadListener { ad, error ->
                    postToMain {
                        isLoadingInterstitial = false
                        if (error == null && ad != null) {
                            ad.onAdExpired = AdExpiredListener { expired ->
                                postToMain {
                                    if (interstitialAd === expired) {
                                        interstitialAd = null
                                        preloadInterstitial()
                                    }
                                }
                            }
                            interstitialAd = ad
                        } else {
                            interstitialAd = null
                            if (error != null) {
                                Log.w(
                                    TAG,
                                    "Unity interstitial load failed (${error.code}): ${error.message}"
                                )
                            }
                        }
                    }
                }
            )
        }
        if (dispatched.isFailure) {
            isLoadingInterstitial = false
            interstitialAd = null
        }
    }

    @MainThread
    fun showInterstitialIfReady(activity: Activity, onDismissed: AdDismissAction) {
        if (isAdFree) {
            onDismissed()
            return
        }
        val ad = interstitialAd
        if (ad == null) {
            preloadInterstitial()
            onDismissed()
            return
        }

        interstitialAd = null
        ad.onAdExpired = null

        var finished = false
        fun finish() {
            postToMain {
                if (finished) return@postToMain
                finished = true
                preloadInterstitial()
                onDismissed()
            }
        }

        val showConfig = ShowConfiguration.Builder().build()
        val shown = runCatching {
            ad.show(
                activity,
                showConfig,
                object : InterstitialShowListener {
                    override fun onStarted(ad: InterstitialAd) = Unit

                    override fun onClicked(ad: InterstitialAd) = Unit

                    override fun onCompleted(ad: InterstitialAd, finishState: ShowFinishState) {
                        finish()
                    }

                    override fun onFailed(ad: InterstitialAd, error: UnityAdsError) {
                        Log.w(TAG, "Unity interstitial show failed (${error.code}): ${error.message}")
                        finish()
                    }
                }
            )
        }
        if (shown.isFailure) {
            finish()
        }
    }

    @MainThread
    fun preloadRewarded() {
        if (!AdUnitConfig.isRewardedEnabled || rewardedAd != null || isLoadingRewarded) return
        if (!_isInitializedFlow.value) {
            pendingRewardedPreload = true
            initialize()
            return
        }

        isLoadingRewarded = true
        val loadConfig = LoadConfiguration.Builder(AdUnitConfig.REWARDED).build()
        val dispatched = runCatching {
            RewardedAd.load(
                loadConfig,
                LoadListener { ad, error ->
                    postToMain {
                        isLoadingRewarded = false
                        if (error == null && ad != null) {
                            ad.onAdExpired = AdExpiredListener { expired ->
                                postToMain {
                                    if (rewardedAd === expired) {
                                        rewardedAd = null
                                        preloadRewarded()
                                    }
                                }
                            }
                            rewardedAd = ad
                        } else {
                            rewardedAd = null
                            if (error != null) {
                                Log.w(
                                    TAG,
                                    "Unity rewarded load failed (${error.code}): ${error.message}"
                                )
                            }
                        }
                    }
                }
            )
        }
        if (dispatched.isFailure) {
            isLoadingRewarded = false
            rewardedAd = null
        }
    }

    @MainThread
    fun showRewardedIfReady(
        activity: Activity,
        onReward: AdRewardAction,
        onDismissedNoReward: AdDismissAction
    ) {
        val ad = rewardedAd
        if (ad == null) {
            preloadRewarded()
            onDismissedNoReward()
            return
        }

        rewardedAd = null
        ad.onAdExpired = null

        var rewardEarned = false
        var finished = false

        fun grantRewardOnce() {
            postToMain {
                if (rewardEarned) return@postToMain
                rewardEarned = true
                onReward()
            }
        }

        fun finish(allowNoRewardCallback: Boolean) {
            postToMain {
                if (finished) return@postToMain
                finished = true
                preloadRewarded()
                if (allowNoRewardCallback && !rewardEarned) {
                    onDismissedNoReward()
                }
            }
        }

        val showConfig = ShowConfiguration.Builder().build()
        val shown = runCatching {
            ad.show(
                activity,
                showConfig,
                object : RewardedShowListener {
                    override fun onStarted(ad: RewardedAd) = Unit

                    override fun onClicked(ad: RewardedAd) = Unit

                    override fun onRewarded(ad: RewardedAd) {
                        grantRewardOnce()
                    }

                    override fun onCompleted(ad: RewardedAd, finishState: ShowFinishState) {
                        if (finishState == ShowFinishState.COMPLETED && !rewardEarned) {
                            grantRewardOnce()
                        }
                        finish(allowNoRewardCallback = true)
                    }

                    override fun onFailed(ad: RewardedAd, error: UnityAdsError) {
                        Log.w(TAG, "Unity rewarded show failed (${error.code}): ${error.message}")
                        finish(allowNoRewardCallback = true)
                    }
                }
            )
        }
        if (shown.isFailure) {
            finish(allowNoRewardCallback = true)
        }
    }

    private inline fun postToMain(crossinline block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post { block() }
        }
    }

    private companion object {
        const val TAG = "UnityAdManager"
    }
}
