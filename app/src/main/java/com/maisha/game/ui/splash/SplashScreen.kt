package com.maisha.game.ui.splash

import android.app.Activity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.maisha.game.R
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.LocalMaishaFontFamily
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MonumentPalettes
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

const val SPLASH_SUNRISE_DURATION_MS = 820
const val SPLASH_HOLD_DURATION_MS = 120
const val SPLASH_FADEOUT_DURATION_MS = 220

object MaishaSplash {

    fun install(activity: Activity, keepOnScreen: AtomicBoolean): SplashScreen {
        return activity.installSplashScreen().apply {
            setKeepOnScreenCondition { keepOnScreen.get() }
        }
    }
}

/**
 * Pure Compose Canvas sunrise mark used on the animated cold-start splash and visual gallery.
 * Allocates paths and sky/ground colors only in `drawWithCache`; frame animation reads
 * [progressProvider] inside `onDrawBehind` with zero per-frame object allocations.
 */
@Composable
fun MaishaSunriseMark(
    progressProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val glowColor = tokens.sunriseEnd
    val sunOuterColor = tokens.sunriseEnd
    val sunCoreColor = tokens.sunriseMid
    val ridgeBackColor = if (tokens.isDark) MonumentPalettes.SplashRidgeDark else MonumentPalettes.SplashRidgeLight
    val ridgeFrontColor = tokens.sunriseStart
    val ridgeHighlightColor = tokens.warm.border

    Box(
        modifier = modifier
            .clipToBounds()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val centerX = w * 0.5f
                val horizonY = h * 0.66f
                val sunRadius = minOf(w, h) * 0.22f
                val rayCount = 7
                val cosAngles = FloatArray(rayCount) { index ->
                    val angle = (-165f + index * 25f) * (PI.toFloat() / 180f)
                    cos(angle)
                }
                val sinAngles = FloatArray(rayCount) { index ->
                    val angle = (-165f + index * 25f) * (PI.toFloat() / 180f)
                    sin(angle)
                }
                val hillBackPath = Path().apply {
                    moveTo(0f, horizonY + h * 0.04f)
                    quadraticTo(w * 0.28f, horizonY - h * 0.06f, w * 0.55f, horizonY + h * 0.02f)
                    quadraticTo(w * 0.80f, horizonY + h * 0.08f, w, horizonY - h * 0.01f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                val hillFrontPath = Path().apply {
                    moveTo(0f, horizonY + h * 0.08f)
                    quadraticTo(w * 0.36f, horizonY + h * 0.14f, w * 0.68f, horizonY + h * 0.04f)
                    quadraticTo(w * 0.86f, horizonY - h * 0.01f, w, horizonY + h * 0.06f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                val auraBrush = Brush.radialGradient(
                    colors = listOf(
                        glowColor.copy(alpha = 0.34f),
                        sunCoreColor.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(centerX, horizonY - sunRadius * 0.2f),
                    radius = sunRadius * 2.75f
                )

                onDrawBehind {
                    val p = progressProvider().coerceIn(0f, 1f)
                    val easedRise = p * (2f - p)
                    val sunCenterY = horizonY + sunRadius * (0.90f - 1.15f * easedRise)
                    val sunCenter = Offset(centerX, sunCenterY)

                    // 1. Ambient dawn glow
                    drawCircle(
                        brush = auraBrush,
                        radius = sunRadius * (1.8f + 0.9f * easedRise),
                        center = Offset(centerX, sunCenterY),
                        alpha = 0.25f + 0.75f * easedRise
                    )

                    // 2. Radiant sunbeams emerging above the horizon
                    val rayProgress = ((p - 0.18f) / 0.82f).coerceIn(0f, 1f)
                    if (rayProgress > 0f) {
                        val rayInner = sunRadius * 1.18f
                        val rayOuter = rayInner + sunRadius * 0.52f * rayProgress
                        val strokeWidthPx = (w * 0.024f).coerceAtLeast(2f)
                        for (i in 0 until rayCount) {
                            val cx = cosAngles[i]
                            val sy = sinAngles[i]
                            drawLine(
                                color = sunOuterColor.copy(alpha = 0.82f * rayProgress),
                                start = Offset(centerX + cx * rayInner, sunCenterY + sy * rayInner),
                                end = Offset(centerX + cx * rayOuter, sunCenterY + sy * rayOuter),
                                strokeWidth = strokeWidthPx,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    // 3. Rising sun disc + molten inner core (painted behind the horizon ridges)
                    drawCircle(
                        color = sunOuterColor,
                        radius = sunRadius,
                        center = sunCenter
                    )
                    drawCircle(
                        color = sunCoreColor,
                        radius = sunRadius * 0.68f,
                        center = sunCenter
                    )

                    // 4. Layered warm ridges foreground masking lower edge of rising sun
                    drawPath(path = hillBackPath, color = ridgeBackColor)
                    drawPath(path = hillFrontPath, color = ridgeFrontColor)

                    // 5. Shimmering horizon thread
                    val lineHalfWidth = w * (0.14f + 0.34f * easedRise)
                    drawLine(
                        color = ridgeHighlightColor.copy(alpha = 0.45f + 0.45f * easedRise),
                        start = Offset(centerX - lineHalfWidth, horizonY + h * 0.06f),
                        end = Offset(centerX + lineHalfWidth, horizonY + h * 0.06f),
                        strokeWidth = (h * 0.018f).coerceAtLeast(1.5f),
                        cap = StrokeCap.Round
                    )
                }
            }
    )
}

/**
 * Animated dawn reveal shown briefly at cold start (< 1.2s total). Uses theme tokens directly so
 * light and dark themes hand off cleanly with zero white flash, and respects [LocalReducedMotion].
 */
@Composable
fun MaishaSunriseSplashOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val sunriseAnim = remember(reducedMotion) {
        Animatable(if (reducedMotion) 1f else 0.06f)
    }
    val overlayAlpha = remember { Animatable(1f) }
    var dismissed by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            delay(SPLASH_HOLD_DURATION_MS.toLong())
        } else {
            sunriseAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = SPLASH_SUNRISE_DURATION_MS,
                    easing = FastOutSlowInEasing
                )
            )
            delay(SPLASH_HOLD_DURATION_MS.toLong())
            overlayAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = SPLASH_FADEOUT_DURATION_MS)
            )
        }
        onFinished()
    }

    val splashDesc = stringResource(R.string.cd_splash_sunrise)
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = if (dismissed > 0f) 0f else overlayAlpha.value }
            .background(tokens.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    dismissed = 1f
                    onFinished()
                }
            )
            .semantics { contentDescription = splashDesc },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            MaishaSunriseMark(
                progressProvider = { sunriseAnim.value },
                modifier = Modifier.size(144.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.label_game_brand_title).uppercase(),
                style = MaterialTheme.typography.headlineLarge,
                fontFamily = LocalMaishaFontFamily.current,
                fontWeight = FontWeight.Black,
                letterSpacing = 3.sp,
                color = tokens.inkPrimary,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = tokens.inkSecondary
            )
        }
    }
}
