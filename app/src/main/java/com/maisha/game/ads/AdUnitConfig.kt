package com.maisha.game.ads

import com.maisha.game.BuildConfig

/**
 * Unity Ads Game ID and Android Placement / Ad Unit IDs from [BuildConfig].
 * Debug enables Unity Ads `testMode`; release sets `testMode = false` with real IDs.
 */
object AdUnitConfig {
    val GAME_ID: String = BuildConfig.UNITY_GAME_ID
    val INTERSTITIAL: String = BuildConfig.AD_INTERSTITIAL
    val REWARDED: String = BuildConfig.AD_REWARDED
    val BANNER: String = BuildConfig.AD_BANNER

    val usingTestAds: Boolean = BuildConfig.USE_TEST_ADS

    val isSdkConfigured: Boolean get() = GAME_ID.isNotBlank()
    val isInterstitialEnabled: Boolean get() = isSdkConfigured && INTERSTITIAL.isNotBlank()
    val isRewardedEnabled: Boolean get() = isSdkConfigured && REWARDED.isNotBlank()
    val isBannerEnabled: Boolean get() = isSdkConfigured && BANNER.isNotBlank()

    val areAdsGloballyEnabled: Boolean
        get() = isInterstitialEnabled || isRewardedEnabled || isBannerEnabled
}
