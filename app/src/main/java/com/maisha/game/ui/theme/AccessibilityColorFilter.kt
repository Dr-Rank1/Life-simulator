package com.maisha.game.ui.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Vision-deficiency simulation modes supported by the accessibility verification harness.
 */
enum class ColorBlindSimulationMode {
    NONE,
    DEUTERANOPIA
}

val LocalColorBlindSimulationMode = staticCompositionLocalOf { ColorBlindSimulationMode.NONE }

/**
 * Color-vision deficiency simulation helpers using Viénot, Brettel & Mollon (1999) sRGB
 * deuteranopia transformation so red-green contrast ambiguity can be inspected on real PNG captures.
 */
object AccessibilityColorFilter {

    /**
     * Standard Viénot (1999) linear-sRGB approximation matrix for deuteranopia (absent M-cones).
     */
    fun deuteranopiaColorMatrix(): ColorMatrix = ColorMatrix(
        floatArrayOf(
            0.625f, 0.375f, 0.0f, 0.0f, 0.0f,
            0.700f, 0.300f, 0.0f, 0.0f, 0.0f,
            0.0f, 0.300f, 0.700f, 0.0f, 0.0f,
            0.0f, 0.0f, 0.0f, 1.0f, 0.0f
        )
    )

    /** Returns a new [Bitmap] with deuteranopia simulation applied to every pixel of [source]. */
    fun simulateDeuteranopia(source: Bitmap): Bitmap {
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint().apply {
            colorFilter = ColorMatrixColorFilter(deuteranopiaColorMatrix())
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return output
    }
}
