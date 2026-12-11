// app/src/main/java/com/maisha/game/ui/navigation/NavAnimations.kt
package com.maisha.game.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import com.maisha.game.ui.theme.MaishaMotion

/**
 * Navigation transitions backed by [MaishaMotion] tokens:
 * - Full-screen top-level routes use fade-through transitions.
 * - Sibling main tabs use directional shared-axis transitions.
 * - Sub-flows (`avatar_picker`, `stats_picker`, `character_stats`) use shallow slide+fade.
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

    /** Full-screen destination fade-through transitions. */
    fun fadeThroughEnter(reducedMotion: Boolean): EnterTransition =
        MaishaMotion.fadeThroughEnter(reducedMotion)

    fun fadeThroughExit(reducedMotion: Boolean): ExitTransition =
        MaishaMotion.fadeThroughExit(reducedMotion)

    /** Directional shared-axis transition between sibling main tabs. */
    fun sharedAxisTabTransition(direction: Int, reducedMotion: Boolean): ContentTransform =
        MaishaMotion.sharedAxisTabTransition(direction = direction, reducedMotion = reducedMotion)

    /** Backward-compatible tab transitions. */
    val tabEnter: EnterTransition
        get() = fadeIn(tween(MaishaMotion.DURATION_STANDARD_MS, easing = MaishaMotion.EasingStandard))

    val tabExit: ExitTransition
        get() = fadeOut(tween(MaishaMotion.DURATION_FAST_MS, easing = MaishaMotion.EasingExit))
}

fun AnimatedContentTransitionScope<*>.defaultEnterForward(): EnterTransition =
    NavAnimations.enterForward

fun AnimatedContentTransitionScope<*>.defaultExitForward(): ExitTransition =
    NavAnimations.exitForward

fun AnimatedContentTransitionScope<*>.defaultPopEnter(): EnterTransition =
    NavAnimations.enterBack

fun AnimatedContentTransitionScope<*>.defaultPopExit(): ExitTransition =
    NavAnimations.exitBack
