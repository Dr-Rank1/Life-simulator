// app/src/main/java/com/maisha/game/ui/components/AppLoadingIndicator.kt (new)
package com.maisha.game.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.theme.GoldAccent
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.MaishaMotion
import com.maisha.game.ui.theme.TealPrimary
import com.maisha.game.ui.theme.rememberShouldRunIdleAnimation

/**
 * Branded pulsing arc spinner — pauses when the app moves to the background or under reduced
 * motion, and drops layered pulse animations on [PerformanceTier.LOW] devices.
 */
@Composable
fun AppLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val shouldAnimateIdle = rememberShouldRunIdleAnimation(layerKey = "app_loading_indicator")
    val tier = LocalPerformanceTier.current

    val sweep: Float
    val pulse: Float
    if (shouldAnimateIdle) {
        val transition = rememberInfiniteTransition(label = "appLoading")
        val animatedSweep by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(MaishaMotion.AGE_UP_MAX_DURATION_MS.toInt(), easing = MaishaMotion.EasingStandard),
                repeatMode = RepeatMode.Restart
            ),
            label = "loadingSweep"
        )
        sweep = animatedSweep
        pulse = if (tier == PerformanceTier.LOW) {
            1f
        } else {
            val animatedPulse by transition.animateFloat(
                initialValue = 0.85f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "loadingPulse"
            )
            animatedPulse
        }
    } else {
        sweep = 0.25f
        pulse = 1f
    }

    Canvas(modifier = modifier.size(size)) {
        val stroke = 3.5.dp.toPx() * pulse
        val diameter = this.size.minDimension - stroke
        val topLeft = Offset(stroke / 2f, stroke / 2f)
        val arcSize = Size(diameter, diameter)
        drawArc(
            color = TealPrimary.copy(alpha = 0.25f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
            topLeft = topLeft,
            size = arcSize
        )
        drawArc(
            color = GoldAccent,
            startAngle = -90f + sweep * 360f,
            sweepAngle = 90f,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
            topLeft = topLeft,
            size = arcSize
        )
    }
}
