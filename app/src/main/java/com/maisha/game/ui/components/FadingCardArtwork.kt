package com.maisha.game.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.LayoutDirection
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.theme.LocalPerformanceTier

/**
 * Renders a bundled card background/trailing illustration that dissolves smoothly
 * into the card surface without showing hard edges or dark corners.
 *
 * Uses [Modifier.drawWithCache] so gradient brushes allocate only on size changes,
 * and falls back to simple alpha-tinted draw on [PerformanceTier.LOW] to avoid
 * offscreen render-target blending on entry-level GPUs.
 */
@Composable
fun FadingCardArtwork(
    @Suppress("UNUSED_PARAMETER") drawableName: String,
    @Suppress("UNUSED_PARAMETER") modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") maxAlpha: Float = 0.34f,
    @Suppress("UNUSED_PARAMETER") scale: Float = 1.18f,
    @Suppress("UNUSED_PARAMETER") leftFadeEndFraction: Float = 0.56f,
    @Suppress("UNUSED_PARAMETER") alignment: Alignment = Alignment.CenterEnd,
    @Suppress("UNUSED_PARAMETER") contentScale: ContentScale = ContentScale.Crop
) {
    // Intentionally suppressed: low-opacity background clipart behind text reduces legibility
    // and creates visual clutter. Surfaces stay crisp and icon-forward instead.
    return
}

@Suppress("unused")
@Composable
private fun LegacyFadingCardArtworkImpl(
    drawableName: String,
    modifier: Modifier = Modifier,
    maxAlpha: Float = 0.34f,
    scale: Float = 1.18f,
    leftFadeEndFraction: Float = 0.56f,
    alignment: Alignment = Alignment.CenterEnd,
    contentScale: ContentScale = ContentScale.Crop
) {
    val performanceTier = LocalPerformanceTier.current
    if (performanceTier == PerformanceTier.LOW) return
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val context = LocalContext.current
    val resId = remember(drawableName, context) {
        runCatching {
            context.resources.getIdentifier(drawableName, "drawable", context.packageName)
        }.getOrDefault(0)
    }
    if (resId == 0) return

    Box(
        modifier = modifier.clipToBounds(),
        contentAlignment = alignment
    ) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = null,
            contentScale = contentScale,
            alpha = maxAlpha,
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    scaleX = if (isRtl) -scale else scale
                    scaleY = scale
                }
                .drawWithCache {
                        val width = size.width
                        val height = size.height
                        val fade = leftFadeEndFraction.coerceIn(0.15f, 0.92f)
                        val hBrush = if (!isRtl) {
                            Brush.horizontalGradient(
                                0.0f to Color.Transparent,
                                (fade * 0.45f).coerceIn(0.05f, 0.85f) to
                                    Color.White.copy(alpha = 0.25f),
                                fade to Color.White,
                                0.94f to Color.White.copy(alpha = 0.72f),
                                1.0f to Color.Transparent
                            )
                        } else {
                            Brush.horizontalGradient(
                                0.0f to Color.Transparent,
                                0.06f to Color.White.copy(alpha = 0.72f),
                                (1f - fade) to Color.White,
                                (1f - fade * 0.45f).coerceIn(0.15f, 0.95f) to
                                    Color.White.copy(alpha = 0.25f),
                                1.0f to Color.Transparent
                            )
                        }
                        val vBrush = Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.14f to Color.White.copy(alpha = 0.80f),
                            0.50f to Color.White,
                            0.86f to Color.White.copy(alpha = 0.80f),
                            1.0f to Color.Transparent
                        )
                        val rBrush = Brush.radialGradient(
                            0.0f to Color.White,
                            0.62f to Color.White.copy(alpha = 0.88f),
                            0.88f to Color.White.copy(alpha = 0.30f),
                            1.0f to Color.Transparent,
                            center = Offset(width * (if (isRtl) 0.44f else 0.56f), height * 0.50f),
                            radius = (size.maxDimension * 0.50f).coerceAtLeast(1f)
                        )
                        val layerPaint = Paint()
                        val boundsRect = Rect(Offset.Zero, size)
                        onDrawWithContent {
                            if (size.width <= 1f || size.height <= 1f) return@onDrawWithContent
                            drawIntoCanvas { canvas ->
                                canvas.saveLayer(boundsRect, layerPaint)
                                drawContent()
                                drawRect(brush = hBrush, blendMode = BlendMode.DstIn)
                                drawRect(brush = vBrush, blendMode = BlendMode.DstIn)
                                drawRect(brush = rBrush, blendMode = BlendMode.DstIn)
                                canvas.restore()
                            }
                        }
                    }
            )
    }
}

/**
 * Curated mapping from character interaction intent to non-emoji bundled illustrations.
 */
object CardArtworkCatalog {
    fun forInteraction(key: String): String = when (key.lowercase()) {
        "talk", "visit", "hug", "care", "family", "babysit", "play_house" -> "img_empty_family"
        "compliment", "celebrate", "praise" -> "img_asset_heirloom_ring"
        "spend_time", "game", "hangout", "hobbies", "club" -> "img_empty_actions"
        "gift", "jewelry", "luxury" -> "img_asset_heirloom_gem"
        "cash", "money", "support", "allowance", "tuition" -> "img_achievement_wealth"
        "advice", "mentor", "read", "study", "wisdom", "milestone" -> "img_stat_smarts"
        "toddler", "cradle", "infant" -> "img_onboarding_welcome"
        "date", "romance", "kiss", "propose", "marry" -> "img_asset_heirloom_ring"
        "therapy", "heal", "doctor", "checkup" -> "img_icon_clinic"
        "travel", "vacation", "trip" -> "img_achievement_worldly"
        "career", "work", "promote", "business" -> "img_nav_career"
        "prank", "mischief", "tease" -> "img_nav_actions"
        "argue", "insult", "conflict", "divorce", "breakup", "distance" -> "img_stat_karma"
        else -> "img_onboarding_choices"
    }

    fun forActionTopic(topic: String): String = when {
        topic.contains("health", ignoreCase = true) ||
            topic.contains("clinic", ignoreCase = true) ||
            topic.contains("doctor", ignoreCase = true) ||
            topic.contains("hospital", ignoreCase = true) -> "img_icon_hospital"
        topic.contains("travel", ignoreCase = true) ||
            topic.contains("emigrat", ignoreCase = true) ||
            topic.contains("relocat", ignoreCase = true) ||
            topic.contains("vacation", ignoreCase = true) -> "img_achievement_worldly"
        topic.contains("educat", ignoreCase = true) ||
            topic.contains("school", ignoreCase = true) ||
            topic.contains("study", ignoreCase = true) ||
            topic.contains("mind", ignoreCase = true) -> "img_stat_smarts"
        topic.contains("crime", ignoreCase = true) ||
            topic.contains("prison", ignoreCase = true) ||
            topic.contains("heist", ignoreCase = true) -> "img_icon_crime_shoplift"
        topic.contains("love", ignoreCase = true) ||
            topic.contains("romance", ignoreCase = true) ||
            topic.contains("date", ignoreCase = true) -> "img_asset_heirloom_ring"
        topic.contains("money", ignoreCase = true) ||
            topic.contains("invest", ignoreCase = true) ||
            topic.contains("hustle", ignoreCase = true) ||
            topic.contains("lottery", ignoreCase = true) ||
            topic.contains("bank", ignoreCase = true) -> "img_achievement_wealth"
        topic.contains("social", ignoreCase = true) ||
            topic.contains("fame", ignoreCase = true) ||
            topic.contains("media", ignoreCase = true) -> "img_job_media"
        topic.contains("legacy", ignoreCase = true) ||
            topic.contains("will", ignoreCase = true) ||
            topic.contains("heirloom", ignoreCase = true) -> "img_asset_heirloom_watch"
        topic.contains("career", ignoreCase = true) ||
            topic.contains("work", ignoreCase = true) -> "img_nav_career"
        topic.contains("fitness", ignoreCase = true) ||
            topic.contains("gym", ignoreCase = true) -> "img_stat_health"
        else -> "img_empty_actions"
    }
}
