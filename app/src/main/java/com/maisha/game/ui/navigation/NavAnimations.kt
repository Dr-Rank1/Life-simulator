// app/src/main/java/com/maisha/game/ui/navigation/NavAnimations.kt
package com.maisha.game.ui.navigation

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaMotion
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow

/**
 * Navigation transitions backed by [MaishaMotion] tokens:
 * - Full-screen top-level routes use fade-through transitions.
 * - Sibling main tabs use directional shared-axis transitions.
 * - Sub-flows (`avatar_picker`, `stats_picker`, `character_stats`) use shallow slide+fade.
 * - Predictive back transitions mirror live back-swipe progress before committing pop/dismiss.
 * - Reduced motion collapses all transitions immediately via [snap].
 */
object NavAnimations {
    val enterForward: EnterTransition
        get() = enterForward(reducedMotion = false)

    val exitForward: ExitTransition
        get() = exitForward(reducedMotion = false)

    val enterBack: EnterTransition
        get() = enterBack(reducedMotion = false)

    val exitBack: ExitTransition
        get() = exitBack(reducedMotion = false)

    fun enterForward(reducedMotion: Boolean): EnterTransition = if (reducedMotion) {
        fadeIn(snap())
    } else {
        slideInHorizontally(
            animationSpec = tween(MaishaMotion.DURATION_STANDARD_MS, easing = MaishaMotion.EasingEmphasized),
            initialOffsetX = { fullWidth -> fullWidth / 5 }
        ) + fadeIn(tween(MaishaMotion.DURATION_STANDARD_MS, easing = MaishaMotion.EasingStandard))
    }

    fun exitForward(reducedMotion: Boolean): ExitTransition = if (reducedMotion) {
        fadeOut(snap())
    } else {
        slideOutHorizontally(
            animationSpec = tween(MaishaMotion.DURATION_FAST_MS, easing = MaishaMotion.EasingExit),
            targetOffsetX = { fullWidth -> -fullWidth / 5 }
        ) + fadeOut(tween(MaishaMotion.DURATION_MICRO_MS, easing = MaishaMotion.EasingExit))
    }

    fun enterBack(reducedMotion: Boolean): EnterTransition = if (reducedMotion) {
        fadeIn(snap())
    } else {
        slideInHorizontally(
            animationSpec = tween(MaishaMotion.DURATION_STANDARD_MS, easing = MaishaMotion.EasingEmphasized),
            initialOffsetX = { fullWidth -> -fullWidth / 5 }
        ) + fadeIn(tween(MaishaMotion.DURATION_STANDARD_MS, easing = MaishaMotion.EasingStandard))
    }

    fun exitBack(reducedMotion: Boolean): ExitTransition = if (reducedMotion) {
        fadeOut(snap())
    } else {
        slideOutHorizontally(
            animationSpec = tween(MaishaMotion.DURATION_FAST_MS, easing = MaishaMotion.EasingExit),
            targetOffsetX = { fullWidth -> fullWidth / 5 }
        ) + fadeOut(tween(MaishaMotion.DURATION_MICRO_MS, easing = MaishaMotion.EasingExit))
    }

    /** Predictive-back pop enter revealing the underlying destination smoothly along the gesture. */
    fun predictivePopEnter(reducedMotion: Boolean): EnterTransition = if (reducedMotion) {
        fadeIn(snap())
    } else {
        slideInHorizontally(
            animationSpec = tween(MaishaMotion.DURATION_STANDARD_MS, easing = MaishaMotion.EasingEmphasized),
            initialOffsetX = { fullWidth -> -fullWidth / 6 }
        ) + scaleIn(
            initialScale = 0.96f,
            animationSpec = tween(MaishaMotion.DURATION_STANDARD_MS, easing = MaishaMotion.EasingEmphasized)
        ) + fadeIn(tween(MaishaMotion.DURATION_FAST_MS, easing = MaishaMotion.EasingStandard))
    }

    /** Predictive-back pop exit matching back swipe scale-down and lateral exit. */
    fun predictivePopExit(reducedMotion: Boolean): ExitTransition = if (reducedMotion) {
        fadeOut(snap())
    } else {
        slideOutHorizontally(
            animationSpec = tween(MaishaMotion.DURATION_FAST_MS, easing = MaishaMotion.EasingExit),
            targetOffsetX = { fullWidth -> fullWidth / 4 }
        ) + scaleOut(
            targetScale = 0.93f,
            animationSpec = tween(MaishaMotion.DURATION_FAST_MS, easing = MaishaMotion.EasingExit)
        ) + fadeOut(tween(MaishaMotion.DURATION_FAST_MS, easing = MaishaMotion.EasingExit))
    }

    /** Full-screen destination fade-through transitions. */
    fun fadeThroughEnter(reducedMotion: Boolean): EnterTransition =
        MaishaMotion.fadeThroughEnter(reducedMotion)

    fun fadeThroughExit(reducedMotion: Boolean): ExitTransition =
        MaishaMotion.fadeThroughExit(reducedMotion)

    /** Predictive fade-through pop enter/exit for modal routes. */
    fun fadeThroughPopEnter(reducedMotion: Boolean): EnterTransition = if (reducedMotion) {
        fadeIn(snap())
    } else {
        fadeIn(tween(MaishaMotion.DURATION_FAST_MS, easing = MaishaMotion.EasingEmphasized)) +
            scaleIn(
                initialScale = 0.96f,
                animationSpec = tween(MaishaMotion.DURATION_STANDARD_MS, easing = MaishaMotion.EasingEmphasized)
            )
    }

    fun fadeThroughPopExit(reducedMotion: Boolean): ExitTransition = if (reducedMotion) {
        fadeOut(snap())
    } else {
        fadeOut(tween(MaishaMotion.DURATION_FAST_MS, easing = MaishaMotion.EasingExit)) +
            scaleOut(
                targetScale = 0.92f,
                animationSpec = tween(MaishaMotion.DURATION_FAST_MS, easing = MaishaMotion.EasingExit)
            )
    }

    /** Directional shared-axis transition between sibling main tabs. */
    fun sharedAxisTabTransition(direction: Int, reducedMotion: Boolean): ContentTransform =
        MaishaMotion.sharedAxisTabTransition(direction = direction, reducedMotion = reducedMotion)

    /** Backward-compatible tab transitions. */
    val tabEnter: EnterTransition
        get() = fadeIn(tween(MaishaMotion.DURATION_STANDARD_MS, easing = MaishaMotion.EasingStandard))

    val tabExit: ExitTransition
        get() = fadeOut(tween(MaishaMotion.DURATION_FAST_MS, easing = MaishaMotion.EasingExit))
}

/**
 * Attaches a Compose [PredictiveBackHandler] to [onBack] and returns a [Modifier] applying the
 * interactive back-gesture scale/shift transform aligned with [MaishaMotion] (step-free under
 * [LocalReducedMotion]).
 */
@Composable
fun rememberPredictiveBackModifier(
    enabled: Boolean,
    onBack: () -> Unit,
    onProgressChanged: ((Float) -> Unit)? = null
): Modifier {
    val reducedMotion = LocalReducedMotion.current
    var backProgress by remember { mutableFloatStateOf(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    val snapBackAnim = remember { Animatable(0f) }

    PredictiveBackHandler(enabled = enabled) { progressFlow: Flow<BackEventCompat> ->
        try {
            progressFlow.collect { event ->
                val clamped = event.progress.coerceIn(0f, 1f)
                swipeEdge = event.swipeEdge
                backProgress = clamped
                onProgressChanged?.invoke(clamped)
            }
            backProgress = 0f
            onProgressChanged?.invoke(0f)
            onBack()
        } catch (_: CancellationException) {
            val start = backProgress
            backProgress = 0f
            onProgressChanged?.invoke(0f)
            if (!reducedMotion && start > 0f) {
                snapBackAnim.snapTo(start)
                snapBackAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = MaishaMotion.springSpec(reducedMotion = false)
                )
            }
        }
    }

    val effectiveProgress = if (backProgress > 0f) backProgress else snapBackAnim.value
    return Modifier.graphicsLayer {
        if (effectiveProgress <= 0f) return@graphicsLayer
        if (reducedMotion) {
            alpha = (1f - effectiveProgress * 0.25f).coerceIn(0.65f, 1f)
        } else {
            val scale = 1f - effectiveProgress * 0.06f
            val dir = if (swipeEdge == BackEventCompat.EDGE_RIGHT) -1f else 1f
            scaleX = scale
            scaleY = scale
            translationX = dir * effectiveProgress * 22.dp.toPx()
            alpha = (1f - effectiveProgress * 0.14f).coerceIn(0.75f, 1f)
        }
    }
}

fun AnimatedContentTransitionScope<*>.defaultEnterForward(): EnterTransition =
    NavAnimations.enterForward

fun AnimatedContentTransitionScope<*>.defaultExitForward(): ExitTransition =
    NavAnimations.exitForward

fun AnimatedContentTransitionScope<*>.defaultPopEnter(): EnterTransition =
    NavAnimations.enterBack

fun AnimatedContentTransitionScope<*>.defaultPopExit(): ExitTransition =
    NavAnimations.exitBack
