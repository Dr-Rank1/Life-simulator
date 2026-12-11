package com.maisha.game.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.maisha.game.performance.PerformanceTier

/**
 * Coherent motion token system shared across navigation, tabs, sheets, Age Up choreography,
 * number rolls, and lifecycle-aware idle layers.
 */
@Immutable
object MaishaMotion {
    /** Micro interactions: chip selection, button release, exit fades. */
    const val DURATION_MICRO_MS: Int = 120

    /** Fast state transitions: floating pill pop, age number flip. */
    const val DURATION_FAST_MS: Int = 180

    /** Standard transitions: tab shared-axis, route fade-through, rolling counters. */
    const val DURATION_STANDARD_MS: Int = 240

    /** Emphasized transforms: bottom sheet container emergence, year recap card entrance. */
    const val DURATION_EMPHASIS_MS: Int = 320

    /** Hard ceiling for the full Age Up choreography (press -> flip -> orb deltas -> recap). */
    const val AGE_UP_MAX_DURATION_MS: Long = 900L

    /** Stagger offset per stat orb in the Age Up cascade. */
    const val AGE_UP_ORB_STAGGER_MS: Int = 65

    /** Maximum concurrent animated idle layers permitted on [PerformanceTier.LOW]. */
    const val MAX_CONCURRENT_IDLE_LAYERS_LOW_TIER: Int = 2

    val EasingStandard: Easing = FastOutSlowInEasing
    val EasingEmphasized: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EasingExit: Easing = FastOutLinearInEasing

    fun <T> tweenSpec(
        durationMs: Int = DURATION_STANDARD_MS,
        delayMillis: Int = 0,
        easing: Easing = EasingStandard,
        reducedMotion: Boolean = false
    ): FiniteAnimationSpec<T> = if (reducedMotion) {
        snap()
    } else {
        tween(durationMillis = durationMs, delayMillis = delayMillis, easing = easing)
    }

    fun <T> springSpec(
        reducedMotion: Boolean = false,
        dampingRatio: Float = Spring.DampingRatioMediumBouncy,
        stiffness: Float = Spring.StiffnessMediumLow
    ): FiniteAnimationSpec<T> = if (reducedMotion) {
        snap()
    } else {
        spring(dampingRatio = dampingRatio, stiffness = stiffness)
    }

    /**
     * Directional Material shared-axis X transition for peer sibling tabs
     * (`direction > 0` slides forward left, `direction < 0` slides backward right).
     */
    fun sharedAxisTabTransition(
        direction: Int,
        reducedMotion: Boolean
    ): ContentTransform {
        if (reducedMotion) {
            return fadeIn(snap()) togetherWith fadeOut(snap())
        }
        val sign = if (direction >= 0) 1 else -1
        return (
            slideInHorizontally(
                animationSpec = tween(DURATION_STANDARD_MS, easing = EasingEmphasized),
                initialOffsetX = { width -> sign * (width / 10) }
            ) + fadeIn(tween(DURATION_STANDARD_MS, easing = EasingStandard))
            ) togetherWith (
            slideOutHorizontally(
                animationSpec = tween(DURATION_FAST_MS, easing = EasingExit),
                targetOffsetX = { width -> -sign * (width / 10) }
            ) + fadeOut(tween(DURATION_MICRO_MS, easing = EasingExit))
            )
    }

    /** Fade-through transition for full-screen top-level destinations. */
    fun fadeThroughEnter(reducedMotion: Boolean): EnterTransition = if (reducedMotion) {
        fadeIn(snap())
    } else {
        fadeIn(
            tween(DURATION_STANDARD_MS, delayMillis = 60, easing = EasingEmphasized)
        ) + scaleIn(
            initialScale = 0.96f,
            animationSpec = tween(DURATION_STANDARD_MS, easing = EasingEmphasized)
        )
    }

    fun fadeThroughExit(reducedMotion: Boolean): ExitTransition = if (reducedMotion) {
        fadeOut(snap())
    } else {
        fadeOut(tween(DURATION_MICRO_MS, easing = EasingExit)) +
            scaleOut(targetScale = 1.02f, animationSpec = tween(DURATION_MICRO_MS, easing = EasingExit))
    }

    /** Vertical numeral roll transition for changing age counters (`Age 16` -> `Age 17`). */
    fun ageFlipTransition(reducedMotion: Boolean): ContentTransform = if (reducedMotion) {
        fadeIn(snap()) togetherWith fadeOut(snap())
    } else {
        (
            slideInVertically(
                animationSpec = tween(DURATION_FAST_MS, easing = EasingEmphasized),
                initialOffsetY = { -it / 2 }
            ) + fadeIn(tween(DURATION_FAST_MS, easing = EasingStandard))
            ) togetherWith (
            slideOutVertically(
                animationSpec = tween(DURATION_MICRO_MS, easing = EasingExit),
                targetOffsetY = { it / 2 }
            ) + fadeOut(tween(DURATION_MICRO_MS, easing = EasingExit))
            )
    }
}

/**
 * Tracks active infinite/idle animated layers across visible screens so the app can enforce
 * [MaishaMotion.MAX_CONCURRENT_IDLE_LAYERS_LOW_TIER] on [PerformanceTier.LOW] devices and pause
 * idle motion whenever the host lifecycle stops or moves to the background.
 */
@Stable
class IdleAnimationRegistry(
    val maxConcurrentLowTier: Int = MaishaMotion.MAX_CONCURRENT_IDLE_LAYERS_LOW_TIER
) {
    private val activeKeys = mutableStateListOf<String>()

    fun register(key: String) {
        if (key !in activeKeys) {
            activeKeys.add(key)
        }
    }

    fun unregister(key: String) {
        activeKeys.remove(key)
    }

    fun isAllowed(
        key: String,
        tier: PerformanceTier,
        lifecycleActive: Boolean,
        reducedMotion: Boolean,
        isScreenVisible: Boolean
    ): Boolean {
        if (!lifecycleActive || reducedMotion || !isScreenVisible) return false
        if (tier != PerformanceTier.LOW) return true
        val index = activeKeys.indexOf(key)
        return index in 0 until maxConcurrentLowTier
    }

    fun activeCount(): Int = activeKeys.size

    fun activeKeysSnapshot(): List<String> = activeKeys.toList()
}

val LocalIdleAnimationRegistry = staticCompositionLocalOf { IdleAnimationRegistry() }

/**
 * Observes [LocalLifecycleOwner] and returns `true` only while the UI is in at least [Lifecycle.State.STARTED]
 * (stopping idle animations immediately when the app enters the background / `onStop`).
 */
@Composable
fun rememberIsLifecycleActive(): State<Boolean> {
    val lifecycleOwner = LocalLifecycleOwner.current
    val activeState = remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            activeState.value = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return activeState
}

/**
 * Coordinates lifecycle state, [LocalReducedMotion], [LocalPerformanceTier], screen visibility,
 * and the Low-tier 2-layer cap before starting any infinite idle animation.
 */
@Composable
fun rememberShouldRunIdleAnimation(
    layerKey: String,
    isScreenVisible: Boolean = true
): Boolean {
    val reducedMotion = LocalReducedMotion.current
    val tier = LocalPerformanceTier.current
    val lifecycleActive = rememberIsLifecycleActive().value
    val registry = LocalIdleAnimationRegistry.current

    val eligible = lifecycleActive && !reducedMotion && isScreenVisible
    DisposableEffect(registry, layerKey, eligible) {
        if (eligible) {
            registry.register(layerKey)
        }
        onDispose {
            registry.unregister(layerKey)
        }
    }

    return registry.isAllowed(
        key = layerKey,
        tier = tier,
        lifecycleActive = lifecycleActive,
        reducedMotion = reducedMotion,
        isScreenVisible = isScreenVisible
    )
}

/**
 * Container-transform reveal modifier applied to sheets and expandable surfaces opening from
 * list rows (`ListRow`, `PersonCard`, `ActionCard`), scaling softly into view and obeying [LocalReducedMotion].
 */
@Composable
fun Modifier.containerTransformSheetEntrance(
    visible: Boolean = true
): Modifier {
    val reducedMotion = LocalReducedMotion.current
    val scale = androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (visible) 1f else 0.96f,
        animationSpec = MaishaMotion.tweenSpec(
            durationMs = MaishaMotion.DURATION_EMPHASIS_MS,
            easing = MaishaMotion.EasingEmphasized,
            reducedMotion = reducedMotion
        ),
        label = "sheetContainerScale"
    )
    val alpha = androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = MaishaMotion.tweenSpec(
            durationMs = MaishaMotion.DURATION_FAST_MS,
            easing = MaishaMotion.EasingStandard,
            reducedMotion = reducedMotion
        ),
        label = "sheetContainerAlpha"
    )
    return if (reducedMotion) {
        this
    } else {
        this.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
            this.alpha = alpha.value
        }
    }
}
