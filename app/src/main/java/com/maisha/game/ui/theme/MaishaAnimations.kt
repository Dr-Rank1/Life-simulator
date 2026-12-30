package com.maisha.game.ui.theme

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.maisha.game.R
import com.maisha.game.performance.PerformanceTier
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay
import nl.dionsegijn.konfetti.compose.KonfettiView
import nl.dionsegijn.konfetti.core.Angle
import nl.dionsegijn.konfetti.core.Party
import nl.dionsegijn.konfetti.core.Position
import nl.dionsegijn.konfetti.core.Spread
import nl.dionsegijn.konfetti.core.emitter.Emitter

/**
 * Staggered spring slide-up + fade-in entrance for feed stories, list rows, and section items.
 * Respects [LocalReducedMotion] and [PerformanceTier.LOW] cleanly with zero idle animation cost.
 */
fun Modifier.staggeredEntrance(
    index: Int,
    triggerKey: Any? = Unit
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    if (reducedMotion || lowTier) return@composed this

    val progress = remember(triggerKey) { Animatable(0f) }
    LaunchedEffect(triggerKey) {
        val delayMs = (index.coerceIn(0, 6) * 28L)
        if (delayMs > 0L) delay(delayMs)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.82f,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }
    this.graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * 18.dp.toPx()
        val s = 0.965f + 0.035f * p
        scaleX = s
        scaleY = s
    }
}

/**
 * Tactile spring press bounce shared by interactive rows, chips, and actions.
 */
fun Modifier.pressBounce(
    pressed: Boolean,
    pressedScale: Float = 0.965f
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "pressBounce"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Bouncy spring pop (`1f -> peakScale -> 1f`) whenever [triggerKey] changes (age up, cash gain,
 * bond increase, stat milestone). Finite and zero-cost at idle.
 */
fun Modifier.celebrationPop(
    triggerKey: Any?,
    peakScale: Float = 1.12f,
    hopDp: Float = 5f
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    if (reducedMotion || lowTier) return@composed this

    var initialized by remember { mutableStateOf(false) }
    val scale = remember { Animatable(1f) }
    val lift = remember { Animatable(0f) }

    LaunchedEffect(triggerKey) {
        if (!initialized) {
            initialized = true
            return@LaunchedEffect
        }
        scale.snapTo(peakScale)
        lift.snapTo(-hopDp)
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }
    LaunchedEffect(triggerKey) {
        if (!initialized) return@LaunchedEffect
        lift.animateTo(
            targetValue = 0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
        translationY = lift.value.dp.toPx()
    }
}

/**
 * Spring scale + upward glide entrance for dialogs and sheets.
 */
fun Modifier.springModalEntrance(
    triggerKey: Any? = Unit
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    if (reducedMotion || lowTier) return@composed this

    val progress = remember(triggerKey) { Animatable(0f) }
    LaunchedEffect(triggerKey) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }
    this.graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        val s = 0.90f + 0.10f * p
        scaleX = s
        scaleY = s
        translationY = (1f - p) * 24.dp.toPx()
    }
}

/**
 * Odometer-style vertical flip transition for incrementing counters (ages, scores, balances).
 */
fun odometerRollTransition(reducedMotion: Boolean): ContentTransform = if (reducedMotion) {
    fadeIn(snap()) togetherWith fadeOut(snap())
} else {
    (slideInVertically(
        animationSpec = spring(
            dampingRatio = 0.76f,
            stiffness = Spring.StiffnessMedium
        )
    ) { fullHeight -> fullHeight } + fadeIn(tween(180))) togetherWith
        (slideOutVertically(animationSpec = tween(160)) { fullHeight -> -fullHeight } + fadeOut(tween(140)))
}

/**
 * Reusable Lottie heart bloom burst backed by `res/raw/lottie_heart_pulse.json`.
 */
@Composable
fun LottieHeartBurst(
    triggerKey: Any?,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    if (reducedMotion || lowTier || triggerKey == null || triggerKey == 0) return

    key(triggerKey) {
        val composition by rememberLottieComposition(
            LottieCompositionSpec.RawRes(R.raw.lottie_heart_pulse)
        )
        val progress by animateLottieCompositionAsState(
            composition = composition,
            iterations = 1,
            speed = 1.15f
        )
        if (composition != null && progress < 0.99f) {
            LottieAnimation(
                composition = composition,
                progress = { progress },
                modifier = modifier
            )
        }
    }
}

/**
 * Reusable Lottie golden coin fountain burst backed by `res/raw/lottie_coin_burst.json`.
 */
@Composable
fun LottieCoinBurst(
    triggerKey: Any?,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    if (reducedMotion || lowTier || triggerKey == null || triggerKey == 0) return

    key(triggerKey) {
        val composition by rememberLottieComposition(
            LottieCompositionSpec.RawRes(R.raw.lottie_coin_burst)
        )
        val progress by animateLottieCompositionAsState(
            composition = composition,
            iterations = 1,
            speed = 1.2f
        )
        if (composition != null && progress < 0.99f) {
            LottieAnimation(
                composition = composition,
                progress = { progress },
                modifier = modifier
            )
        }
    }
}

/**
 * Reusable Lottie sparkle burst backed by `com.airbnb.android:lottie-compose` and
 * `res/raw/lottie_sparkle_burst.json`.
 */
@Composable
fun LottieSparkleBurst(
    triggerKey: Any?,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    if (reducedMotion || lowTier) return

    key(triggerKey) {
        val composition by rememberLottieComposition(
            LottieCompositionSpec.RawRes(R.raw.lottie_sparkle_burst)
        )
        val progress by animateLottieCompositionAsState(
            composition = composition,
            iterations = 1,
            speed = 1.15f
        )
        if (composition != null && progress < 0.99f) {
            LottieAnimation(
                composition = composition,
                progress = { progress },
                modifier = modifier
            )
        }
    }
}

/**
 * Builds dual-cannon physics [Party] configs for `nl.dionsegijn:konfetti-compose`.
 */
fun buildKonfettiParties(
    colors: List<Color>,
    grand: Boolean
): List<Party> {
    val argb = colors.map { it.toArgb() }.ifEmpty {
        listOf(0xFFFBBF24.toInt(), 0xFF10B981.toInt(), 0xFF38BDF8.toInt(), 0xFFF97316.toInt())
    }
    return if (grand) {
        listOf(
            Party(
                speed = 12f,
                maxSpeed = 34f,
                damping = 0.9f,
                angle = Angle.RIGHT - 45,
                spread = Spread.SMALL,
                colors = argb,
                timeToLive = 1_900L,
                position = Position.Relative(0.0, 0.45),
                emitter = Emitter(duration = 160, TimeUnit.MILLISECONDS).max(48)
            ),
            Party(
                speed = 12f,
                maxSpeed = 34f,
                damping = 0.9f,
                angle = Angle.LEFT + 45,
                spread = Spread.SMALL,
                colors = argb,
                timeToLive = 1_900L,
                position = Position.Relative(1.0, 0.45),
                emitter = Emitter(duration = 160, TimeUnit.MILLISECONDS).max(48)
            ),
            Party(
                speed = 4f,
                maxSpeed = 16f,
                damping = 0.92f,
                angle = Angle.BOTTOM,
                spread = Spread.WIDE,
                colors = argb,
                timeToLive = 2_100L,
                position = Position.Relative(0.5, 0.0),
                emitter = Emitter(duration = 250, TimeUnit.MILLISECONDS).max(42)
            )
        )
    } else {
        listOf(
            Party(
                speed = 8f,
                maxSpeed = 24f,
                damping = 0.88f,
                angle = Angle.TOP,
                spread = 75,
                colors = argb,
                timeToLive = 1_150L,
                position = Position.Relative(0.5, 0.90),
                emitter = Emitter(duration = 110, TimeUnit.MILLISECONDS).max(24)
            )
        )
    }
}

/**
 * Non-blocking Konfetti particle burst fired whenever the player ages up:
 * a crisp upward spark above the `+ Age` orb every year, and a grand dual-cannon shower
 * on landmark birthdays (18, 21, 30, 40, 50, 60, 75, 100).
 */
@Composable
fun AgeUpKonfettiOverlay(
    currentAge: Int,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    val tokens = MaishaKitTheme.tokens
    var lastObservedAge by remember { mutableIntStateOf(currentAge) }
    var burstNonce by remember { mutableIntStateOf(0) }
    var burstGrand by remember { mutableStateOf(false) }

    LaunchedEffect(currentAge) {
        if (currentAge > lastObservedAge) {
            burstGrand = currentAge in setOf(18, 21, 30, 40, 50, 60, 75, 100)
            burstNonce++
        }
        lastObservedAge = currentAge
    }

    if (reducedMotion || lowTier || burstNonce == 0) return

    var activeNonce by remember { mutableIntStateOf(0) }
    LaunchedEffect(burstNonce) {
        activeNonce = burstNonce
        delay(if (burstGrand) 2_300L else 1_350L)
        if (activeNonce == burstNonce) {
            activeNonce = 0
        }
    }

    if (activeNonce > 0) {
        val colors = remember(tokens) {
            listOf(
                tokens.positive.accent,
                tokens.warm.accent,
                tokens.brand.accent,
                tokens.info.accent
            )
        }
        val parties = remember(activeNonce, burstGrand, colors) {
            buildKonfettiParties(colors = colors, grand = burstGrand)
        }
        key(activeNonce) {
            KonfettiView(
                modifier = modifier.fillMaxSize(),
                parties = parties
            )
        }
    }
}
