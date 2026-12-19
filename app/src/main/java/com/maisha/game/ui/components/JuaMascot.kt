package com.maisha.game.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.theme.JuaMascotPalettes
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone

/**
 * Six expressive poses for Jua, Maisha's golden-chested tropical sunbird guide.
 */
enum class JuaPose {
    IDLE,
    WAVE,
    CELEBRATE,
    THINK,
    WORRIED,
    POINT
}

/**
 * Canvas-vector mascot Jua rigged with lightweight `graphicsLayer` motion (eye blink + wing/bob cycle).
 * Strictly static on [PerformanceTier.LOW] and [LocalReducedMotion].
 *
 * IMPORTANT: Never render during tragic/sad life events or funerals.
 */
@Composable
fun JuaMascot(
    pose: JuaPose = JuaPose.IDLE,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    contentDescriptionText: String? = null
) {
    val skipMotion = LocalReducedMotion.current || LocalPerformanceTier.current == PerformanceTier.LOW
    val defaultCd = stringResource(R.string.jua_mascot_cd_fmt, pose.name.lowercase())
    val cd = contentDescriptionText ?: defaultCd

    val bobOffsetYPx: Float
    val wingFlapDeg: Float
    val eyeOpenScaleY: Float
    if (!skipMotion) {
        val transition = rememberInfiniteTransition(label = "juaMascotRig")
        val bob by transition.animateFloat(
            initialValue = -1.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "juaBob"
        )
        val flap by transition.animateFloat(
            initialValue = -5f,
            targetValue = if (pose == JuaPose.CELEBRATE || pose == JuaPose.WAVE) 12f else 5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "juaFlap"
        )
        val blink by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 3600
                    1f at 0
                    1f at 3200
                    0.12f at 3360
                    1f at 3520
                },
                repeatMode = RepeatMode.Restart
            ),
            label = "juaBlink"
        )
        bobOffsetYPx = bob
        wingFlapDeg = flap
        eyeOpenScaleY = blink
    } else {
        bobOffsetYPx = 0f
        wingFlapDeg = 0f
        eyeOpenScaleY = 1f
    }

    val headTiltDeg = when (pose) {
        JuaPose.THINK -> -6f
        JuaPose.WORRIED -> 4f
        else -> 0f
    }

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = cd }
            .graphicsLayer {
                translationY = bobOffsetYPx * density * 0.55f
                rotationZ = headTiltDeg
            }
    ) {
        // Base sunlit sunbird silhouette & breast feathers
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height

            // Soft sunlit aura behind Jua
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        JuaMascotPalettes.ChestHighlight.copy(alpha = 0.28f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.50f, h * 0.54f),
                    radius = w * 0.48f
                ),
                center = Offset(w * 0.50f, h * 0.54f),
                radius = w * 0.48f
            )

            // Dark navy fanned tail feathers trailing left-down
            val tailPath = Path().apply {
                moveTo(w * 0.34f, h * 0.62f)
                lineTo(w * 0.10f, h * 0.72f)
                lineTo(w * 0.16f, h * 0.80f)
                lineTo(w * 0.36f, h * 0.72f)
                close()
            }
            drawPath(tailPath, JuaMascotPalettes.WingSlate)

            // Iridescent teal plump torso + crown
            drawOval(
                brush = Brush.verticalGradient(
                    colors = listOf(JuaMascotPalettes.FeatherEmerald, JuaMascotPalettes.FeatherTeal)
                ),
                topLeft = Offset(w * 0.26f, h * 0.22f),
                size = Size(w * 0.52f, h * 0.56f)
            )
            // Crown crest feather tuft
            val crest = Path().apply {
                moveTo(w * 0.44f, h * 0.24f)
                quadraticTo(w * 0.50f, h * 0.10f, w * 0.60f, h * 0.23f)
                close()
            }
            drawPath(crest, JuaMascotPalettes.FeatherEmerald)

            // Golden amber sun-breast patch
            drawOval(
                brush = Brush.verticalGradient(
                    colors = listOf(JuaMascotPalettes.ChestHighlight, JuaMascotPalettes.ChestGold)
                ),
                topLeft = Offset(w * 0.40f, h * 0.42f),
                size = Size(w * 0.34f, h * 0.32f)
            )

            // Delicate curved nectar beak pointing right
            val beak = Path().apply {
                moveTo(w * 0.72f, h * 0.34f)
                quadraticTo(w * 0.90f, h * 0.36f, w * 0.93f, h * 0.44f)
                quadraticTo(w * 0.83f, h * 0.42f, w * 0.71f, h * 0.42f)
                close()
            }
            drawPath(beak, JuaMascotPalettes.BeakDark)

            // Cheerful cheek blush (except worried)
            if (pose != JuaPose.WORRIED) {
                drawCircle(
                    color = JuaMascotPalettes.CheekBlush.copy(alpha = 0.55f),
                    radius = w * 0.055f,
                    center = Offset(w * 0.57f, h * 0.43f)
                )
            }

            // Tiny perched claws at bottom
            val clawStroke = Stroke(width = (w * 0.032f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
            drawLine(JuaMascotPalettes.BeakDark, Offset(w * 0.44f, h * 0.76f), Offset(w * 0.44f, h * 0.87f), strokeWidth = clawStroke.width, cap = StrokeCap.Round)
            drawLine(JuaMascotPalettes.BeakDark, Offset(w * 0.57f, h * 0.76f), Offset(w * 0.57f, h * 0.87f), strokeWidth = clawStroke.width, cap = StrokeCap.Round)

            // Pose-specific top ornaments
            when (pose) {
                JuaPose.CELEBRATE -> {
                    val sAnchors = listOf(
                        Offset(w * 0.24f, h * 0.16f),
                        Offset(w * 0.52f, h * 0.08f),
                        Offset(w * 0.80f, h * 0.15f)
                    )
                    sAnchors.forEachIndexed { idx, c ->
                        val r = w * if (idx == 1) 0.065f else 0.05f
                        drawLine(JuaMascotPalettes.SparkleGold, Offset(c.x, c.y - r), Offset(c.x, c.y + r), strokeWidth = 2f, cap = StrokeCap.Round)
                        drawLine(JuaMascotPalettes.SparkleGold, Offset(c.x - r, c.y), Offset(c.x + r, c.y), strokeWidth = 2f, cap = StrokeCap.Round)
                    }
                }
                JuaPose.THINK -> {
                    drawCircle(JuaMascotPalettes.ThoughtCloud, w * 0.035f, Offset(w * 0.68f, h * 0.20f))
                    drawCircle(JuaMascotPalettes.ThoughtCloud, w * 0.055f, Offset(w * 0.78f, h * 0.11f))
                }
                JuaPose.WORRIED -> {
                    drawOval(
                        color = JuaMascotPalettes.DropBlue,
                        topLeft = Offset(w * 0.24f, h * 0.22f),
                        size = Size(w * 0.065f, h * 0.095f)
                    )
                }
                else -> Unit
            }
        }

        // Rigged animated eye (graphicsLayer scaleY blink)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { scaleY = if (pose == JuaPose.CELEBRATE) 1f else eyeOpenScaleY }
        ) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.62f
            val cy = h * 0.35f
            if (pose == JuaPose.CELEBRATE) {
                drawArc(
                    color = JuaMascotPalettes.WingSlate,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx - w * 0.06f, cy - h * 0.04f),
                    size = Size(w * 0.12f, h * 0.09f),
                    style = Stroke(width = (w * 0.038f).coerceAtLeast(1.6f), cap = StrokeCap.Round)
                )
            } else {
                drawCircle(JuaMascotPalettes.WingSlate, radius = w * 0.055f, center = Offset(cx, cy))
                drawCircle(JuaMascotPalettes.WhiteHighlight, radius = w * 0.020f, center = Offset(cx + w * 0.015f, cy - h * 0.015f))
                if (pose == JuaPose.WORRIED) {
                    drawLine(
                        color = JuaMascotPalettes.WingSlate,
                        start = Offset(cx - w * 0.07f, cy - h * 0.07f),
                        end = Offset(cx + w * 0.05f, cy - h * 0.09f),
                        strokeWidth = (w * 0.03f).coerceAtLeast(1.4f),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // Rigged animated wing layer (graphicsLayer rotationZ by pose + idle flap)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = when (pose) {
                        JuaPose.WAVE -> -36f - wingFlapDeg
                        JuaPose.CELEBRATE -> -48f - wingFlapDeg
                        JuaPose.POINT -> -12f + (wingFlapDeg * 0.35f)
                        JuaPose.WORRIED -> 14f
                        else -> wingFlapDeg
                    }
                }
        ) {
            val w = this.size.width
            val h = this.size.height
            when (pose) {
                JuaPose.POINT -> {
                    val pointerWing = Path().apply {
                        moveTo(w * 0.34f, h * 0.56f)
                        quadraticTo(w * 0.66f, h * 0.58f, w * 0.90f, h * 0.65f)
                        quadraticTo(w * 0.62f, h * 0.69f, w * 0.32f, h * 0.65f)
                        close()
                    }
                    drawPath(pointerWing, JuaMascotPalettes.WingSlate)
                    drawCircle(
                        color = JuaMascotPalettes.SparkleGold,
                        radius = w * 0.035f,
                        center = Offset(w * 0.91f, h * 0.64f)
                    )
                }
                JuaPose.THINK -> {
                    val chinWing = Path().apply {
                        moveTo(w * 0.34f, h * 0.50f)
                        quadraticTo(w * 0.52f, h * 0.42f, w * 0.62f, h * 0.48f)
                        quadraticTo(w * 0.48f, h * 0.62f, w * 0.30f, h * 0.58f)
                        close()
                    }
                    drawPath(chinWing, JuaMascotPalettes.WingSlate)
                }
                JuaPose.CELEBRATE -> {
                    // Both wing crests raised in celebration
                    rotate(-18f, pivot = Offset(w * 0.34f, h * 0.48f)) {
                        drawOval(
                            color = JuaMascotPalettes.WingSlate,
                            topLeft = Offset(w * 0.14f, h * 0.34f),
                            size = Size(w * 0.24f, h * 0.15f)
                        )
                    }
                    rotate(22f, pivot = Offset(w * 0.66f, h * 0.48f)) {
                        drawOval(
                            color = JuaMascotPalettes.WingSlate,
                            topLeft = Offset(w * 0.62f, h * 0.32f),
                            size = Size(w * 0.24f, h * 0.14f)
                        )
                    }
                }
                else -> {
                    drawOval(
                        color = JuaMascotPalettes.WingSlate,
                        topLeft = Offset(w * 0.26f, h * 0.44f),
                        size = Size(w * 0.26f, h * 0.16f)
                    )
                    drawOval(
                        color = JuaMascotPalettes.FeatherTeal,
                        topLeft = Offset(w * 0.29f, h * 0.46f),
                        size = Size(w * 0.18f, h * 0.08f)
                    )
                }
            }
        }
    }
}

/**
 * Compact 3-dot branded pulsing loader replacing bare Material spinners inside buttons/controls.
 * Falls back cleanly to calm static opacity dots on [PerformanceTier.LOW] and [LocalReducedMotion].
 */
@Composable
fun MaishaButtonPulseDots(
    color: Color,
    modifier: Modifier = Modifier,
    dotSize: Dp = 5.dp
) {
    val skipMotion = LocalReducedMotion.current || LocalPerformanceTier.current == PerformanceTier.LOW
    val phase: Float = if (!skipMotion) {
        val transition = rememberInfiniteTransition(label = "pulseDots")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dotPhase"
        )
        anim
    } else {
        1f
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0..2) {
            val active = if (skipMotion) 0.78f - i * 0.16f else {
                val dist = kotlin.math.abs(phase - i).coerceAtMost(1.5f)
                (1f - dist * 0.48f).coerceIn(0.32f, 1f)
            }
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(color.copy(alpha = active))
            )
        }
    }
}

/**
 * Non-blocking inline offline notice paired with Jua for optional network flavor/sync features.
 */
@Composable
fun InlineOfflineFlavorNotice(
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.jua_offline_flavor_title),
    body: String = stringResource(R.string.jua_offline_flavor_body),
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null
) {
    val tokens = MaishaKitTheme.tokens
    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = LedgeCardVariant.TINTED,
        tone = Tone.INFO,
        hasLedge = false,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            JuaMascot(pose = JuaPose.WORRIED, size = 40.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.info.onContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (!actionLabel.isNullOrBlank() && onActionClick != null) {
                    LedgeButton(
                        text = actionLabel,
                        onClick = onActionClick,
                        variant = LedgeButtonVariant.SECONDARY,
                        size = LedgeButtonSize.SMALL,
                        tone = Tone.INFO,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
            if (onDismiss != null) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.dismiss_notice),
                        tint = tokens.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Cheerful Jua Ad-Free supporter thank-you banner used in Dynasty Vault & Settings.
 */
@Composable
fun AdFreeThankYouBanner(
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = LedgeCardVariant.TINTED,
        tone = Tone.POSITIVE,
        hasLedge = false,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            JuaMascot(pose = JuaPose.CELEBRATE, size = 44.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.jua_ad_free_thank_you_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.positive.onContainer
                )
                Text(
                    text = stringResource(R.string.jua_ad_free_thank_you_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
