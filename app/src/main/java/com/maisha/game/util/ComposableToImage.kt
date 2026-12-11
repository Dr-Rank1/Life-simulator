// app/src/main/java/com/maisha/game/util/ComposableToImage.kt
package com.maisha.game.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.content.FileProvider
import com.maisha.game.BuildConfig
import java.io.File
import java.io.FileOutputStream

/**
 * Captures a Composable by rendering it in an off-screen [ComposeView].
 *
 * Uses a fixed reference density (`2.0f`, fontScale `1.0f`) when [normalizeShareDensity] is true
 * so `1080x1920` exports maintain identical 540x960dp visual proportions on every phone DPI,
 * and temporarily attaches invisibly to the host [Activity] decorView when available so Compose
 * finds a valid Recomposer / LifecycleOwner reliably across Android 8–14 and Robolectric.
 */
object ComposableToImage {

    fun captureComposableAsBitmap(
        context: Context,
        widthPx: Int,
        heightPx: Int,
        normalizeShareDensity: Boolean = true,
        content: @Composable () -> Unit
    ): Bitmap {
        val composeView = ComposeView(context).apply {
            visibility = View.INVISIBLE
            layoutParams = ViewGroup.LayoutParams(widthPx, heightPx)
            setContent {
                if (normalizeShareDensity) {
                    CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = 1f)) {
                        content()
                    }
                } else {
                    content()
                }
            }
        }

        val decorGroup = findActivity(context)?.window?.decorView as? ViewGroup
        if (decorGroup != null && composeView.parent == null) {
            decorGroup.addView(composeView)
        }
        return try {
            val widthSpec = View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY)
            val heightSpec = View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY)
            composeView.measure(widthSpec, heightSpec)
            composeView.layout(0, 0, widthPx, heightPx)
            captureComposableAsBitmap(composeView)
        } finally {
            decorGroup?.removeView(composeView)
        }
    }

    fun captureComposableAsBitmap(view: View): Bitmap {
        val bitmap = Bitmap.createBitmap(
            view.measuredWidth.coerceAtLeast(1),
            view.measuredHeight.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        view.draw(canvas)
        return bitmap
    }

    fun saveBitmapToCache(context: Context, bitmap: Bitmap): Uri {
        val shareDir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(shareDir, "life_card_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { output ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                throw IllegalStateException("Bitmap compression failed")
            }
        }
        return FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            file
        )
    }

    private tailrec fun findActivity(context: Context?): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper -> findActivity(context.baseContext)
        else -> null
    }
}
