// app/src/main/java/com/maisha/game/ui/components/AdaptiveBannerAd.kt
package com.maisha.game.ui.components

import android.app.Activity
import android.util.Log
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.unity3d.ads.BannerAd
import com.unity3d.ads.BannerConfiguration
import com.unity3d.ads.BannerShowListener
import com.unity3d.ads.BannerSize
import com.unity3d.ads.LoadListener
import com.unity3d.ads.UnityAdsError

private const val TABLET_BANNER_MIN_WIDTH_DP = 728
private const val TAG = "UnityAdaptiveBanner"

private class BannerStateHolder {
    var disposed: Boolean = false
    var bannerAd: BannerAd? = null
}

@Composable
fun AdaptiveBannerAd(
    adUnitId: String,
    isSdkInitialized: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val bannerSize: BannerSize = remember(context) {
        val displayMetrics = context.resources.displayMetrics
        val adWidthDp = (displayMetrics.widthPixels / displayMetrics.density).toInt()
        if (adWidthDp >= TABLET_BANNER_MIN_WIDTH_DP) {
            BannerSize.leaderboard
        } else {
            BannerSize.standard
        }
    }

    if (activity == null || adUnitId.isBlank() || !isSdkInitialized) return

    key(adUnitId, isSdkInitialized) {
        val holder = remember(adUnitId) { BannerStateHolder() }

        AndroidView(
            modifier = modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            factory = { ctx ->
                FrameLayout(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                    val container = this
                    val bannerConfig = BannerConfiguration.Builder(
                        adUnitId,
                        bannerSize,
                        object : BannerShowListener {
                            override fun onImpression(ad: BannerAd) = Unit

                            override fun onClicked(ad: BannerAd) = Unit

                            override fun onFailedToShow(ad: BannerAd, error: UnityAdsError) {
                                Log.w(TAG, "Unity banner show failed (${error.code}): ${error.message}")
                            }
                        }
                    ).build()

                    runCatching {
                        BannerAd.load(
                            bannerConfig,
                            LoadListener { ad, error ->
                                container.post {
                                    if (holder.disposed) return@post
                                    if (error == null && ad != null) {
                                        holder.bannerAd = ad
                                        val adView = ad.view
                                        (adView.parent as? ViewGroup)?.removeView(adView)
                                        container.removeAllViews()
                                        container.addView(
                                            adView,
                                            FrameLayout.LayoutParams(
                                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                                Gravity.CENTER_HORIZONTAL
                                            )
                                        )
                                    } else if (error != null) {
                                        Log.w(
                                            TAG,
                                            "Unity banner load failed (${error.code}): ${error.message}"
                                        )
                                    }
                                }
                            }
                        )
                    }.onFailure { err ->
                        Log.w(TAG, "Unity banner load threw: ${err.message}")
                    }
                }
            },
            onRelease = { container ->
                holder.disposed = true
                holder.bannerAd?.onAdExpired = null
                holder.bannerAd = null
                container.removeAllViews()
            }
        )
    }
}
