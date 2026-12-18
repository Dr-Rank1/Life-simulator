// app/src/main/java/com/maisha/game/ui/avatar/ProceduralAvatarPortrait.kt
package com.maisha.game.ui.avatar

import android.graphics.Bitmap
import android.util.LruCache
import androidx.annotation.VisibleForTesting
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.maisha.game.data.model.AgeStage
import com.maisha.game.data.model.AgingDetails
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.EyewearStyle
import com.maisha.game.data.model.FacialHairStyle
import com.maisha.game.data.model.ageStageFor
import com.maisha.game.domain.CollectionsCatalog
import com.maisha.game.domain.DailyStreakState
import java.util.concurrent.atomic.AtomicLong

/**
 * Cache key for offscreen rasterized list portraits.
 * Keyed by sanitized [config], [expression], [stage], and quantized [sizePx].
 */
@Immutable
data class AvatarBitmapCacheKey(
    val config: AvatarConfig,
    val expression: Expression,
    val stage: AgeStage,
    val sizePx: Int
)

/**
 * Process-wide bounded LRU cache of pre-rendered procedural portraits for scrollable lists
 * (PersonCard, heir cards, slot picker) so list scrolling blits a cached [ImageBitmap]
 * instead of re-tessellating dozens of Bezier paths every frame.
 */
object AvatarBitmapCache {
    private const val MAX_CACHED_PORTRAITS = 128

    private val lock = Any()
    private val cache = LruCache<AvatarBitmapCacheKey, ImageBitmap>(MAX_CACHED_PORTRAITS)
    private val hits = AtomicLong(0L)
    private val misses = AtomicLong(0L)

    fun getOrRender(
        key: AvatarBitmapCacheKey,
        density: Density,
        layoutDirection: LayoutDirection,
        render: DrawScope.() -> Unit
    ): ImageBitmap? {
        synchronized(lock) {
            cache.get(key)?.let { cached ->
                hits.incrementAndGet()
                return cached
            }
        }
        val sizePx = key.sizePx.coerceIn(32, 256)
        val androidBitmap = runCatching {
            Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        }.getOrNull() ?: return null
        val bitmap = androidBitmap.asImageBitmap()
        val canvas = ComposeCanvas(bitmap)
        CanvasDrawScope().draw(
            density = density,
            layoutDirection = layoutDirection,
            canvas = canvas,
            size = Size(sizePx.toFloat(), sizePx.toFloat())
        ) {
            render()
        }
        bitmap.prepareToDraw()
        synchronized(lock) {
            cache.get(key)?.let { existing ->
                hits.incrementAndGet()
                return existing
            }
            cache.put(key, bitmap)
            misses.incrementAndGet()
        }
        return bitmap
    }

    @VisibleForTesting
    fun hitCount(): Long = hits.get()

    @VisibleForTesting
    fun missCount(): Long = misses.get()

    @VisibleForTesting
    fun size(): Int = synchronized(lock) { cache.size() }

    @VisibleForTesting
    fun clearForTest() {
        synchronized(lock) {
            cache.evictAll()
        }
        hits.set(0L)
        misses.set(0L)
    }
}

/**
 * Pre-renders or retrieves a cached circular avatar [ImageBitmap] keyed by
 * `(avatarConfig, expression, stage, sizePx)` from [AvatarBitmapCache].
 * Canvas composables such as the family tree call this once per visible node so
 * pan and scroll frames allocate zero bitmaps or paths.
 */
@Composable
fun rememberCachedAvatarBitmap(
    config: AvatarConfig,
    age: Int,
    expression: Expression,
    sizePx: Int
): ImageBitmap? {
    val stage = remember(age) { ageStageFor(age) }
    val safeConfig = remember(config) { AvatarAssetMapper.sanitize(config) }
    val rawSkinColor = remember(safeConfig.skinTone) {
        AvatarAssetMapper.skinTint(safeConfig.skinTone)
    }
    val rawHairColor = remember(safeConfig.hairColor, stage, safeConfig.agingDetails) {
        AvatarAssetMapper.hairTint(safeConfig.hairColor, stage, safeConfig.agingDetails)
    }
    val rawOutfitColor = remember(safeConfig.outfitColor) {
        AvatarAssetMapper.outfitTint(safeConfig.outfitColor)
    }
    val isSeniorOrGray = remember(stage, safeConfig.agingDetails, age) {
        stage == AgeStage.SENIOR ||
            safeConfig.agingDetails == AgingDetails.GRAYING ||
            safeConfig.agingDetails == AgingDetails.WRINKLES_AND_GRAYING ||
            age >= 60
    }
    val effectiveHairColor = remember(rawHairColor, isSeniorOrGray) {
        if (isSeniorOrGray) lerpColor(rawHairColor, AvatarColors.SeniorSlate, 0.75f) else rawHairColor
    }
    val allowAdultFeatures = remember(age, stage) {
        age >= 14 && stage != AgeStage.BABY && stage != AgeStage.CHILD
    }
    val allowGlasses = remember(stage, allowAdultFeatures, safeConfig.eyewear) {
        stage != AgeStage.BABY &&
            (allowAdultFeatures || safeConfig.eyewear != EyewearStyle.READING_GLASSES)
    }
    val palette = remember(rawSkinColor, effectiveHairColor, rawOutfitColor) {
        ProceduralAvatarPalette.create(
            skinColor = rawSkinColor,
            hairColor = effectiveHairColor,
            outfitColor = rawOutfitColor
        )
    }
    val clampedPx = sizePx.coerceIn(32, 256)
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    return remember(
        safeConfig,
        expression,
        stage,
        clampedPx,
        palette,
        isSeniorOrGray,
        allowAdultFeatures,
        allowGlasses
    ) {
        val key = AvatarBitmapCacheKey(
            config = safeConfig,
            expression = expression,
            stage = stage,
            sizePx = clampedPx
        )
        AvatarBitmapCache.getOrRender(key, density, layoutDirection) {
            val sx = size.width / 100f
            val sy = size.height / 100f
            scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
                drawProceduralAvatar(
                    config = safeConfig,
                    stage = stage,
                    expression = expression,
                    palette = palette,
                    isSeniorOrGray = isSeniorOrGray,
                    allowAdultFeatures = allowAdultFeatures,
                    allowGlasses = allowGlasses
                )
            }
        }
    }
}

/**
 * High-fidelity, offline procedural 2D character portrait engine.
 *
 * When [useCachedBitmap] is true (list rows such as PersonCard, heir cards, slot cards),
 * renders once to a cached [ImageBitmap] keyed by `(avatarConfig, expression, stage, size)`
 * so list scrolls avoid live vector draw calls. Hero portraits pass `useCachedBitmap = false`
 * to redraw live with zero per-frame allocations inside `DrawScope`.
 */
@Composable
fun ProceduralAvatarPortrait(
    config: AvatarConfig,
    age: Int,
    expression: Expression,
    modifier: Modifier = Modifier,
    useCachedBitmap: Boolean = false,
    frameId: String? = null
) {
    val stage = remember(age) { ageStageFor(age) }
    val safeConfig = remember(config) { AvatarAssetMapper.sanitize(config) }

    val rawSkinColor = remember(safeConfig.skinTone) {
        AvatarAssetMapper.skinTint(safeConfig.skinTone)
    }
    val rawHairColor = remember(safeConfig.hairColor, stage, safeConfig.agingDetails) {
        AvatarAssetMapper.hairTint(safeConfig.hairColor, stage, safeConfig.agingDetails)
    }
    val rawOutfitColor = remember(safeConfig.outfitColor) {
        AvatarAssetMapper.outfitTint(safeConfig.outfitColor)
    }

    val isSeniorOrGray = remember(stage, safeConfig.agingDetails, age) {
        stage == AgeStage.SENIOR ||
            safeConfig.agingDetails == AgingDetails.GRAYING ||
            safeConfig.agingDetails == AgingDetails.WRINKLES_AND_GRAYING ||
            age >= 60
    }

    val effectiveHairColor = remember(rawHairColor, isSeniorOrGray) {
        if (isSeniorOrGray) {
            lerpColor(rawHairColor, AvatarColors.SeniorSlate, 0.75f)
        } else {
            rawHairColor
        }
    }

    val allowAdultFeatures = remember(age, stage) {
        age >= 14 && stage != AgeStage.BABY && stage != AgeStage.CHILD
    }
    val allowGlasses = remember(stage, allowAdultFeatures, safeConfig.eyewear) {
        stage != AgeStage.BABY &&
            (allowAdultFeatures || safeConfig.eyewear != EyewearStyle.READING_GLASSES)
    }

    val palette = remember(rawSkinColor, effectiveHairColor, rawOutfitColor) {
        ProceduralAvatarPalette.create(
            skinColor = rawSkinColor,
            hairColor = effectiveHairColor,
            outfitColor = rawOutfitColor
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
    ) {
        if (useCachedBitmap) {
            val density = LocalDensity.current
            val layoutDirection = LocalLayoutDirection.current
            val minDimDp = if (maxWidth < maxHeight) maxWidth else maxHeight
            val sizePx = with(density) { minDimDp.roundToPx().coerceIn(32, 256) }
            val bitmap = remember(
                safeConfig,
                expression,
                stage,
                sizePx,
                palette,
                isSeniorOrGray,
                allowAdultFeatures,
                allowGlasses
            ) {
                val key = AvatarBitmapCacheKey(
                    config = safeConfig,
                    expression = expression,
                    stage = stage,
                    sizePx = sizePx
                )
                AvatarBitmapCache.getOrRender(key, density, layoutDirection) {
                    val sx = size.width / 100f
                    val sy = size.height / 100f
                    scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
                        drawProceduralAvatar(
                            config = safeConfig,
                            stage = stage,
                            expression = expression,
                            palette = palette,
                            isSeniorOrGray = isSeniorOrGray,
                            allowAdultFeatures = allowAdultFeatures,
                            allowGlasses = allowGlasses
                        )
                    }
                }
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                ) {
                    val sx = size.width / 100f
                    val sy = size.height / 100f
                    scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
                        drawProceduralAvatar(
                            config = safeConfig,
                            stage = stage,
                            expression = expression,
                            palette = palette,
                            isSeniorOrGray = isSeniorOrGray,
                            allowAdultFeatures = allowAdultFeatures,
                            allowGlasses = allowGlasses
                        )
                    }
                }
            }
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            ) {
                val sx = size.width / 100f
                val sy = size.height / 100f
                scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
                    drawProceduralAvatar(
                        config = safeConfig,
                        stage = stage,
                        expression = expression,
                        palette = palette,
                        isSeniorOrGray = isSeniorOrGray,
                        allowAdultFeatures = allowAdultFeatures,
                        allowGlasses = allowGlasses
                    )
                }
            }
        }
        if (frameId != null) {
            AvatarFrameOverlay(
                frameId = frameId,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Vector cosmetic portrait frame ring rendered with pre-allocated strokes/brushes.
 */
@Composable
fun AvatarFrameOverlay(
    frameId: String?,
    modifier: Modifier = Modifier
) {
    if (frameId.isNullOrBlank()) return
    val spec = remember(frameId) { CollectionsCatalog.frameSpecOrDefault(frameId) }
    val primary = remember(spec.primaryColorHex) { Color(spec.primaryColorHex) }
    val accent = remember(spec.accentColorHex) { Color(spec.accentColorHex) }
    val ringBrush = remember(primary, accent) {
        Brush.sweepGradient(colors = listOf(primary, accent, primary))
    }
    val outerStrokeWidthRatio = remember(frameId) {
        when (frameId) {
            DailyStreakState.DEFAULT_FRAME_ID -> 0.055f
            "frame_eternal_flame", "frame_kente_gold" -> 0.09f
            else -> 0.075f
        }
    }
    val accentFill = remember(accent) { accent }
    Canvas(modifier = modifier) {
        val minDim = size.minDimension
        val ringStroke = (minDim * outerStrokeWidthRatio).coerceAtLeast(2f)
        val innerStroke = (minDim * 0.025f).coerceAtLeast(1f)
        val radius = (minDim - ringStroke) / 2f
        if (radius <= 0f) return@Canvas

        drawCircle(
            brush = ringBrush,
            radius = radius,
            style = Stroke(width = ringStroke)
        )
        drawCircle(
            color = accentFill.copy(alpha = 0.55f),
            radius = (radius - ringStroke * 0.6f).coerceAtLeast(1f),
            style = Stroke(width = innerStroke)
        )

        if (frameId != DailyStreakState.DEFAULT_FRAME_ID) {
            val markerRadius = (ringStroke * 0.42f).coerceAtLeast(2f)
            val cx = center.x
            val cy = center.y
            drawCircle(color = accentFill, radius = markerRadius, center = Offset(cx, cy - radius))
            drawCircle(color = accentFill, radius = markerRadius, center = Offset(cx, cy + radius))
            if (frameId == "frame_cobalt_star" || frameId == "frame_jade_dynasty" || frameId == "frame_eternal_flame") {
                drawCircle(color = primary, radius = markerRadius * 0.85f, center = Offset(cx - radius, cy))
                drawCircle(color = primary, radius = markerRadius * 0.85f, center = Offset(cx + radius, cy))
            }
        }
    }
}

private object AvatarColors {
    val BackdropTop = Color(0xFFF8FAFC)
    val BackdropBottom = Color(0xFFE2E8F0)
    val InnerRing = Color(0xFF94A3B8).copy(alpha = 0.35f)
    val SeniorSlate = Color(0xFF94A3B8)
    val DarkSlate = Color(0xFF1E293B)
    val DeepPupil = Color(0xFF0F172A)
    val BrowLightFallback = Color(0xFF475569)
    val TearDrop = Color(0xFF38BDF8).copy(alpha = 0.85f)
    val CatchlightSecondary = Color.White.copy(alpha = 0.75f)
    val CheekBlushCenter = Color(0xFFF43F5E).copy(alpha = 0.16f)
    val Freckle = Color(0xFF78350F).copy(alpha = 0.32f)
    val BeautyMark = Color(0xFF29150B)
    val GrinInterior = Color(0xFF881337)
    val Tongue = Color(0xFFFB7185)
    val SurprisedInterior = Color(0xFF4C0519)
    val SheenWhite = Color.White.copy(alpha = 0.16f)
    val OnesieButtonWhite = Color.White.copy(alpha = 0.85f)
    val SunglassesFill = Color(0xFF0F172A).copy(alpha = 0.88f)
    val SunglassesFrame = Color(0xFF0F172A)
    val TortoiseFrame = Color(0xFF451A03)
    val LensSlash = Color.White.copy(alpha = 0.30f)
    val BeanieBody = Color(0xFF0F172A)
    val BeanieBrim = Color(0xFF1E293B)
    val EarringGold = Color(0xFFF59E0B)
    val EarringHighlight = Color.White.copy(alpha = 0.9f)
    val PinPetal = Color(0xFFF43F5E)
    val PinCore = Color(0xFFFDE047)
    val ShoulderShadowBottom = Color.Black.copy(alpha = 0.16f)
}

@Immutable
private class ProceduralAvatarPalette(
    val skin: Color,
    val skinDark10: Color,
    val skinDark12: Color,
    val skinDark16: Color,
    val skinDark18: Color,
    val skinDark20: Color,
    val skinDark35: Color,
    val skinDark42: Color,
    val skinDark52: Color,
    val skinLight08: Color,
    val skinLight14: Color,
    val hair: Color,
    val hairDark12: Color,
    val hairDark18: Color,
    val hairDark20: Color,
    val hairLight12: Color,
    val beard: Color,
    val beardStubble: Color,
    val brow: Color,
    val outfit: Color,
    val outfitLight20: Color,
    val outfitLight35: Color,
    val backdropBrush: Brush,
    val shoulderShadowBrush: Brush,
    val foreheadGlowBrush: Brush,
    val leftBlushBrush: Brush,
    val rightBlushBrush: Brush
) {
    companion object {
        private val SharedBackdropBrush = Brush.verticalGradient(
            colors = listOf(AvatarColors.BackdropTop, AvatarColors.BackdropBottom),
            startY = 0f,
            endY = 100f
        )
        private val SharedShoulderShadowBrush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, AvatarColors.ShoulderShadowBottom),
            startY = 78f,
            endY = 100f
        )
        private val SharedLeftBlushBrush = Brush.radialGradient(
            colors = listOf(AvatarColors.CheekBlushCenter, Color.Transparent),
            center = Offset(33f, 48f),
            radius = 8.5f
        )
        private val SharedRightBlushBrush = Brush.radialGradient(
            colors = listOf(AvatarColors.CheekBlushCenter, Color.Transparent),
            center = Offset(67f, 48f),
            radius = 8.5f
        )

        fun create(skinColor: Color, hairColor: Color, outfitColor: Color): ProceduralAvatarPalette {
            val skinLight08 = skinColor.lighten(0.08f)
            val lipDark = skinColor.darken(0.42f)
            val browColor = if (hairColor.red > 0.65f && hairColor.green > 0.65f && hairColor.blue > 0.65f) {
                AvatarColors.BrowLightFallback
            } else {
                hairColor.darken(0.12f)
            }
            return ProceduralAvatarPalette(
                skin = skinColor,
                skinDark10 = skinColor.darken(0.10f),
                skinDark12 = skinColor.darken(0.12f),
                skinDark16 = skinColor.darken(0.16f),
                skinDark18 = skinColor.darken(0.18f),
                skinDark20 = skinColor.darken(0.20f),
                skinDark35 = skinColor.darken(0.35f),
                skinDark42 = lipDark,
                skinDark52 = lipDark.darken(0.10f),
                skinLight08 = skinLight08,
                skinLight14 = skinColor.lighten(0.14f),
                hair = hairColor,
                hairDark12 = hairColor.darken(0.12f),
                hairDark18 = hairColor.darken(0.18f),
                hairDark20 = hairColor.darken(0.20f),
                hairLight12 = hairColor.lighten(0.12f),
                beard = hairColor.darken(0.08f),
                beardStubble = hairColor.copy(alpha = 0.22f),
                brow = browColor,
                outfit = outfitColor,
                outfitLight20 = outfitColor.lighten(0.20f),
                outfitLight35 = outfitColor.lighten(0.35f),
                backdropBrush = SharedBackdropBrush,
                shoulderShadowBrush = SharedShoulderShadowBrush,
                foreheadGlowBrush = Brush.radialGradient(
                    colors = listOf(skinLight08, Color.Transparent),
                    center = Offset(50f, 27f),
                    radius = 22f
                ),
                leftBlushBrush = SharedLeftBlushBrush,
                rightBlushBrush = SharedRightBlushBrush
            )
        }
    }
}

/** Pre-built immutable vector geometry paths & strokes so DrawScope executes zero allocations per frame. */
private object AvatarPortraitGeometry {
    // Reusable Strokes
    val Stroke1_0Round = Stroke(width = 1.0f, cap = StrokeCap.Round)
    val Stroke1_1Round = Stroke(width = 1.1f, cap = StrokeCap.Round)
    val Stroke1_2 = Stroke(width = 1.2f)
    val Stroke1_2Round = Stroke(width = 1.2f, cap = StrokeCap.Round)
    val Stroke1_3Round = Stroke(width = 1.3f, cap = StrokeCap.Round)
    val Stroke1_4 = Stroke(width = 1.4f)
    val Stroke1_4Round = Stroke(width = 1.4f, cap = StrokeCap.Round)
    val Stroke1_5 = Stroke(width = 1.5f)
    val Stroke1_5Round = Stroke(width = 1.5f, cap = StrokeCap.Round)
    val Stroke1_6Round = Stroke(width = 1.6f, cap = StrokeCap.Round)
    val Stroke1_8 = Stroke(width = 1.8f)
    val Stroke1_8Round = Stroke(width = 1.8f, cap = StrokeCap.Round)
    val Stroke2_0Round = Stroke(width = 2.0f, cap = StrokeCap.Round)
    val Stroke2_2Round = Stroke(width = 2.2f, cap = StrokeCap.Round)
    val Stroke2_4Round = Stroke(width = 2.4f, cap = StrokeCap.Round)

    // Coordinates & offsets
    val Center50 = Offset(50f, 50f)
    val ForeheadCenter = Offset(50f, 27f)
    val BlushLeftCenter = Offset(33f, 48f)
    val BlushRightCenter = Offset(67f, 48f)
    val BeautyMarkCenter = Offset(62f, 54f)
    val NoseTipCenter = Offset(50f, 45.8f)
    val OnesieBtn1 = Offset(50f, 89f)
    val OnesieBtn2 = Offset(50f, 94f)
    val BabyCurlDotL = Offset(46f, 16f)
    val BabyCurlDotR = Offset(54f, 16f)
    val AfroCoil1 = Offset(36f, 12f)
    val AfroCoil2 = Offset(50f, 8f)
    val AfroCoil3 = Offset(64f, 12f)
    val EyeLeftCenter = Offset(37f, 36f)
    val EyeRightCenter = Offset(63f, 36f)
    val Catch1Left = Offset(38.2f, 34.8f)
    val Catch1Right = Offset(64.2f, 34.8f)
    val Catch2Left = Offset(35.8f, 37.0f)
    val Catch2Right = Offset(61.8f, 37.0f)
    val TearLeft = Offset(33f, 38.5f)
    val TearRight = Offset(67f, 38.5f)
    val EarringCenter = Offset(24f, 48f)
    val EarringHighlight = Offset(23.6f, 47.6f)
    val PinCenter = Offset(68f, 23f)

    val FreckleDots = arrayOf(
        Offset(45f, 45f), Offset(47f, 47f), Offset(53f, 46f), Offset(55f, 48f),
        Offset(36f, 48f), Offset(38f, 50f), Offset(62f, 49f), Offset(64f, 47f)
    )

    // Back hair
    val LocsLeft = Path().apply {
        moveTo(28f, 38f)
        cubicTo(18f, 54f, 16f, 74f, 18f, 96f)
        lineTo(34f, 96f)
        cubicTo(32f, 76f, 32f, 54f, 35f, 44f)
        close()
    }
    val LocsRight = Path().apply {
        moveTo(72f, 38f)
        cubicTo(82f, 54f, 84f, 74f, 82f, 96f)
        lineTo(66f, 96f)
        cubicTo(68f, 76f, 68f, 54f, 65f, 44f)
        close()
    }
    val BobBack = Path().apply {
        moveTo(23f, 32f)
        cubicTo(15f, 46f, 15f, 66f, 25f, 75f)
        lineTo(75f, 75f)
        cubicTo(85f, 66f, 85f, 46f, 77f, 32f)
        cubicTo(68f, 20f, 32f, 20f, 23f, 32f)
        close()
    }
    val WavesLeft = Path().apply {
        moveTo(24f, 30f)
        cubicTo(14f, 46f, 12f, 70f, 14f, 98f)
        lineTo(34f, 98f)
        cubicTo(30f, 75f, 28f, 55f, 32f, 38f)
        close()
    }
    val WavesRight = Path().apply {
        moveTo(76f, 30f)
        cubicTo(86f, 46f, 88f, 70f, 86f, 98f)
        lineTo(66f, 98f)
        cubicTo(70f, 75f, 72f, 55f, 68f, 38f)
        close()
    }
    val Puff = Path().apply {
        moveTo(36f, 14f)
        cubicTo(30f, 8f, 32f, -2f, 42f, -2f)
        cubicTo(45f, -8f, 55f, -8f, 58f, -2f)
        cubicTo(68f, -2f, 70f, 8f, 64f, 14f)
        cubicTo(70f, 18f, 66f, 25f, 58f, 24f)
        lineTo(42f, 24f)
        cubicTo(34f, 25f, 30f, 18f, 36f, 14f)
        close()
    }
    val AfroBack = Path().apply {
        moveTo(22f, 38f)
        cubicTo(16f, 24f, 22f, 4f, 42f, 2f)
        cubicTo(46f, 0f, 54f, 0f, 58f, 2f)
        cubicTo(78f, 4f, 84f, 24f, 78f, 38f)
        close()
    }

    // Shoulders & neck
    val Shoulders = Path().apply {
        moveTo(-5f, 105f)
        cubicTo(10f, 84f, 24f, 78f, 37f, 78f)
        lineTo(63f, 78f)
        cubicTo(76f, 78f, 90f, 84f, 105f, 105f)
        lineTo(105f, 105f)
        lineTo(-5f, 105f)
        close()
    }
    val OnesieBib = Path().apply {
        moveTo(38f, 78f)
        cubicTo(42f, 87f, 58f, 87f, 62f, 78f)
    }
    val Collar = Path().apply {
        moveTo(36f, 78f)
        cubicTo(42f, 85f, 58f, 85f, 64f, 78f)
    }
    val NeckBaby = Path().apply {
        moveTo(41f, 56f)
        lineTo(39f, 79f)
        lineTo(61f, 79f)
        lineTo(59f, 56f)
        close()
    }
    val NeckAdult = Path().apply {
        moveTo(39f, 56f)
        lineTo(37f, 79f)
        lineTo(63f, 79f)
        lineTo(61f, 56f)
        close()
    }
    val ChinShadow = Path().apply {
        moveTo(38f, 62f)
        cubicTo(44f, 69f, 56f, 69f, 62f, 62f)
        cubicTo(56f, 65.5f, 44f, 65.5f, 38f, 62f)
        close()
    }

    // Ears & Head
    val LeftEar = Path().apply {
        moveTo(27f, 35f)
        cubicTo(19f, 38f, 18f, 48f, 26f, 50f)
        close()
    }
    val LeftEarContour = Path().apply {
        moveTo(25f, 38f)
        cubicTo(21f, 41f, 21f, 46f, 25f, 47f)
    }
    val RightEar = Path().apply {
        moveTo(73f, 35f)
        cubicTo(81f, 38f, 82f, 48f, 74f, 50f)
        close()
    }
    val RightEarContour = Path().apply {
        moveTo(75f, 38f)
        cubicTo(79f, 41f, 79f, 46f, 75f, 47f)
    }
    val HeadBabyChild = Path().apply {
        moveTo(50f, 15f)
        cubicTo(68f, 15f, 75f, 26f, 75f, 38f)
        cubicTo(75f, 50f, 73f, 59f, 64f, 64f)
        cubicTo(58f, 67.5f, 42f, 67.5f, 36f, 64f)
        cubicTo(27f, 59f, 25f, 50f, 25f, 38f)
        cubicTo(25f, 26f, 32f, 15f, 50f, 15f)
        close()
    }
    val HeadTeenAdult = Path().apply {
        moveTo(50f, 11f)
        cubicTo(68f, 11f, 74f, 22f, 74f, 36f)
        cubicTo(74f, 46f, 71f, 54f, 65f, 60f)
        cubicTo(59f, 66f, 55f, 70f, 50f, 70.5f)
        cubicTo(45f, 70f, 41f, 66f, 35f, 60f)
        cubicTo(29f, 54f, 26f, 46f, 26f, 36f)
        cubicTo(26f, 22f, 32f, 11f, 50f, 11f)
        close()
    }
    val HeadSenior = Path().apply {
        moveTo(50f, 11f)
        cubicTo(68f, 11f, 74f, 23f, 74f, 37f)
        cubicTo(74f, 48f, 72f, 56f, 65f, 61f)
        cubicTo(59f, 67f, 55f, 71f, 50f, 71.5f)
        cubicTo(45f, 71f, 41f, 67f, 35f, 61f)
        cubicTo(28f, 56f, 26f, 48f, 26f, 37f)
        cubicTo(26f, 23f, 32f, 11f, 50f, 11f)
        close()
    }

    val JawShadow = Path().apply {
        moveTo(33f, 58f)
        cubicTo(42f, 68f, 58f, 68f, 67f, 58f)
    }
    val LeftDimple = Path().apply {
        moveTo(34f, 54.5f)
        cubicTo(33f, 56f, 33f, 57.5f, 34f, 59f)
    }
    val RightDimple = Path().apply {
        moveTo(66f, 54.5f)
        cubicTo(67f, 56f, 67f, 57.5f, 66f, 59f)
    }
    val Nose = Path().apply {
        moveTo(49f, 42f)
        cubicTo(48.5f, 45f, 48.5f, 47f, 50f, 47.5f)
        cubicTo(51.8f, 47.5f, 52.5f, 46f, 53.5f, 44.5f)
    }

    // Eyes
    val HappyCrescentL = Path().apply {
        moveTo(31.5f, 38f)
        cubicTo(34.5f, 32.5f, 39.5f, 32.5f, 42.5f, 38f)
    }
    val HappyCrescentR = Path().apply {
        moveTo(57.5f, 38f)
        cubicTo(60.5f, 32.5f, 65.5f, 32.5f, 68.5f, 38f)
    }
    val HappyCreaseL = Path().apply {
        moveTo(33f, 40.5f)
        cubicTo(37f, 42f, 40f, 42f, 41.5f, 40.5f)
    }
    val HappyCreaseR = Path().apply {
        moveTo(58.5f, 40.5f)
        cubicTo(60f, 42f, 63f, 42f, 67f, 40.5f)
    }
    val LeftSclera = Path().apply {
        moveTo(32f, 36f)
        cubicTo(34f, 32.5f, 40f, 32.5f, 42f, 36f)
        cubicTo(40f, 39.5f, 34f, 39.5f, 32f, 36f)
        close()
    }
    val RightSclera = Path().apply {
        moveTo(58f, 36f)
        cubicTo(60f, 32.5f, 66f, 32.5f, 68f, 36f)
        cubicTo(66f, 39.5f, 60f, 39.5f, 58f, 36f)
        close()
    }
    val AngryLashL = Path().apply { moveTo(31.5f, 34.5f); lineTo(42.5f, 37.5f) }
    val AngryLashR = Path().apply { moveTo(57.5f, 37.5f); lineTo(68.5f, 34.5f) }
    val SadLashL = Path().apply { moveTo(31.5f, 38f); cubicTo(34f, 33f, 40f, 34f, 42.5f, 36.5f) }
    val SadLashR = Path().apply { moveTo(57.5f, 36.5f); cubicTo(60f, 34f, 66f, 33f, 68.5f, 38f) }
    val StdLashL = Path().apply { moveTo(31.5f, 36f); cubicTo(34f, 32f, 40f, 32f, 42.5f, 36f) }
    val StdLashR = Path().apply { moveTo(57.5f, 36f); cubicTo(60f, 32f, 66f, 32f, 68.5f, 36f) }

    // Brows
    val HappyBrowL = Path().apply { moveTo(31f, 29f); cubicTo(34.5f, 27f, 38.5f, 27f, 42f, 29.5f) }
    val HappyBrowR = Path().apply { moveTo(58f, 29.5f); cubicTo(61.5f, 27f, 65.5f, 27f, 69f, 29f) }
    val AngryBrowL = Path().apply { moveTo(31f, 27.5f); lineTo(42.5f, 32f) }
    val AngryBrowR = Path().apply { moveTo(57.5f, 32f); lineTo(69f, 27.5f) }
    val SadBrowL = Path().apply { moveTo(31f, 32f); lineTo(42f, 28.5f) }
    val SadBrowR = Path().apply { moveTo(58f, 28.5f); lineTo(69f, 32f) }
    val SurprisedBrowL = Path().apply { moveTo(31f, 27.5f); cubicTo(34.5f, 25f, 38.5f, 25f, 42f, 27.5f) }
    val SurprisedBrowR = Path().apply { moveTo(58f, 27.5f); cubicTo(61.5f, 25f, 65.5f, 25f, 69f, 27.5f) }
    val NeutralBrowL = Path().apply { moveTo(31f, 30.5f); cubicTo(34.5f, 29.5f, 38.5f, 29.5f, 42f, 31f) }
    val NeutralBrowR = Path().apply { moveTo(58f, 31f); cubicTo(61.5f, 29.5f, 65.5f, 29.5f, 69f, 30.5f) }

    // Mouths
    val Grin = Path().apply {
        moveTo(41f, 54f)
        lineTo(59f, 54f)
        cubicTo(59f, 63f, 41f, 63f, 41f, 54f)
        close()
    }
    val Teeth = Path().apply {
        moveTo(41.5f, 54f)
        lineTo(58.5f, 54f)
        lineTo(58.5f, 56.5f)
        cubicTo(53f, 57.2f, 47f, 57.2f, 41.5f, 56.5f)
        close()
    }
    val Tongue = Path().apply {
        moveTo(45f, 63f)
        cubicTo(46f, 59.5f, 54f, 59.5f, 55f, 63f)
        close()
    }
    val TickLeft = Path().apply { moveTo(39.5f, 53.5f); lineTo(41f, 54.5f) }
    val TickRight = Path().apply { moveTo(60.5f, 53.5f); lineTo(59f, 54.5f) }
    val Frown = Path().apply { moveTo(43f, 58.5f); cubicTo(47f, 55.5f, 53f, 55.5f, 57f, 58.5f) }
    val FrownCornerL = Path().apply { moveTo(43f, 58.5f); lineTo(42.2f, 59.5f) }
    val FrownCornerR = Path().apply { moveTo(57f, 58.5f); lineTo(57.8f, 59.5f) }
    val Scowl = Path().apply { moveTo(43f, 58f); cubicTo(47f, 56f, 53f, 56f, 57f, 57.5f) }
    val OMouth = Path().apply {
        moveTo(46.5f, 57f)
        cubicTo(46.5f, 53f, 53.5f, 53f, 53.5f, 57f)
        cubicTo(53.5f, 61f, 46.5f, 61f, 46.5f, 57f)
        close()
    }
    val NeutralSmile = Path().apply { moveTo(43f, 56f); cubicTo(47f, 57.5f, 53f, 57.5f, 57f, 56f) }
    val LowerLip = Path().apply { moveTo(47f, 59.5f); cubicTo(49f, 60.5f, 51f, 60.5f, 53f, 59.5f) }

    // Facial hair
    val Stubble = Path().apply {
        moveTo(32f, 56f)
        cubicTo(38f, 66f, 46f, 70.5f, 50f, 70.5f)
        cubicTo(54f, 70.5f, 62f, 66f, 68f, 56f)
        cubicTo(60f, 64f, 40f, 64f, 32f, 56f)
        close()
    }
    val Mustache = Path().apply {
        moveTo(50f, 50.5f)
        cubicTo(47f, 49.5f, 42f, 51.5f, 40.5f, 54f)
        cubicTo(43f, 56f, 47f, 54f, 50f, 52.5f)
        cubicTo(53f, 54f, 57f, 56f, 59.5f, 54f)
        cubicTo(58f, 51.5f, 53f, 49.5f, 50f, 50.5f)
        close()
    }
    val ChinBeard = Path().apply {
        moveTo(43f, 59f)
        cubicTo(41f, 64f, 45f, 70.5f, 50f, 70.5f)
        cubicTo(55f, 70.5f, 59f, 64f, 57f, 59f)
        cubicTo(54f, 62f, 46f, 62f, 43f, 59f)
        close()
    }
    val FullBeard = Path().apply {
        moveTo(25.5f, 42f)
        cubicTo(26f, 56f, 35f, 68f, 50f, 72f)
        cubicTo(65f, 68f, 74f, 56f, 74.5f, 42f)
        cubicTo(71f, 45f, 68f, 54f, 61f, 58f)
        cubicTo(55f, 61f, 45f, 61f, 39f, 58f)
        cubicTo(32f, 54f, 29f, 45f, 25.5f, 42f)
        close()
    }

    // Wrinkles
    val Wrinkle1 = Path().apply { moveTo(38f, 21f); cubicTo(44f, 19.5f, 56f, 19.5f, 62f, 21f) }
    val Wrinkle2 = Path().apply { moveTo(40f, 24f); cubicTo(45f, 22.5f, 55f, 22.5f, 60f, 24f) }
    val LaughL = Path().apply { moveTo(43.5f, 48f); cubicTo(40.5f, 53f, 40.5f, 57f, 42f, 60f) }
    val LaughR = Path().apply { moveTo(56.5f, 48f); cubicTo(59.5f, 53f, 59.5f, 57f, 58f, 60f) }

    // Front hair
    val BabyCurl = Path().apply {
        moveTo(50f, 15f)
        cubicTo(52f, 10f, 47f, 7f, 45f, 11f)
        cubicTo(43f, 15f, 48f, 17f, 52f, 16f)
    }
    val Buzz = Path().apply {
        moveTo(26f, 32f)
        cubicTo(26f, 18f, 34f, 10f, 50f, 10f)
        cubicTo(66f, 10f, 74f, 18f, 74f, 32f)
        cubicTo(70f, 24f, 62f, 18f, 50f, 17f)
        cubicTo(38f, 18f, 30f, 24f, 26f, 32f)
        close()
    }
    val Quiff = Path().apply {
        moveTo(25f, 32f)
        cubicTo(25f, 16f, 34f, 7f, 50f, 7f)
        cubicTo(68f, 7f, 76f, 18f, 76f, 30f)
        cubicTo(72f, 25f, 65f, 22f, 56f, 22f)
        cubicTo(45f, 22f, 36f, 26f, 30f, 30f)
        close()
    }
    val QuiffSwoop = Path().apply {
        moveTo(32f, 20f)
        cubicTo(45f, 13f, 62f, 13f, 68f, 22f)
        cubicTo(56f, 19f, 42f, 21f, 32f, 20f)
        close()
    }
    val Afro = Path().apply {
        moveTo(22f, 38f)
        cubicTo(16f, 25f, 22f, 5f, 40f, 3f)
        cubicTo(45f, 1f, 55f, 1f, 60f, 3f)
        cubicTo(78f, 5f, 84f, 25f, 78f, 38f)
        cubicTo(74f, 25f, 62f, 18f, 50f, 17f)
        cubicTo(38f, 18f, 26f, 25f, 22f, 38f)
        close()
    }
    val LocsFront = Path().apply {
        moveTo(25f, 34f)
        cubicTo(25f, 18f, 35f, 8f, 50f, 8f)
        cubicTo(65f, 8f, 75f, 18f, 75f, 34f)
        cubicTo(70f, 26f, 62f, 20f, 50f, 20f)
        cubicTo(38f, 20f, 30f, 26f, 25f, 34f)
        close()
    }
    val BraidParts = arrayOf(
        Path().apply { moveTo(50f, 8f); lineTo(36f, 22f) },
        Path().apply { moveTo(50f, 8f); lineTo(46f, 21f) },
        Path().apply { moveTo(50f, 8f); lineTo(54f, 21f) },
        Path().apply { moveTo(50f, 8f); lineTo(64f, 22f) }
    )
    val BobFront = Path().apply {
        moveTo(24f, 36f)
        cubicTo(24f, 16f, 34f, 7f, 50f, 7f)
        cubicTo(66f, 7f, 76f, 16f, 76f, 36f)
        cubicTo(73f, 28f, 64f, 22f, 50f, 22f)
        cubicTo(36f, 22f, 27f, 28f, 24f, 36f)
        close()
    }
    val CrownCap = Path().apply {
        moveTo(25f, 30f)
        cubicTo(26f, 14f, 35f, 6f, 50f, 6f)
        cubicTo(65f, 6f, 74f, 14f, 75f, 30f)
        cubicTo(70f, 22f, 60f, 18f, 50f, 18f)
        cubicTo(40f, 18f, 30f, 22f, 25f, 30f)
        close()
    }
    val CurtainLeft = Path().apply {
        moveTo(50f, 15f)
        cubicTo(44f, 18f, 32f, 25f, 26f, 38f)
        cubicTo(30f, 28f, 40f, 21f, 50f, 19f)
        close()
    }
    val CurtainRight = Path().apply {
        moveTo(50f, 15f)
        cubicTo(56f, 18f, 68f, 25f, 74f, 38f)
        cubicTo(70f, 28f, 60f, 21f, 50f, 19f)
        close()
    }
    val Sleek = Path().apply {
        moveTo(25f, 32f)
        cubicTo(26f, 20f, 35f, 14f, 50f, 14f)
        cubicTo(65f, 14f, 74f, 20f, 75f, 32f)
        cubicTo(70f, 26f, 60f, 22f, 50f, 22f)
        cubicTo(40f, 22f, 30f, 26f, 25f, 32f)
        close()
    }
    val SwirlL = Path().apply { moveTo(29f, 26f); cubicTo(27f, 28f, 28f, 30f, 30f, 29f) }
    val SwirlR = Path().apply { moveTo(71f, 26f); cubicTo(73f, 28f, 72f, 30f, 70f, 29f) }
    val Crop = Path().apply {
        moveTo(26f, 33f)
        cubicTo(26f, 18f, 33f, 7f, 50f, 7f)
        cubicTo(67f, 7f, 74f, 18f, 74f, 33f)
        cubicTo(70f, 25f, 62f, 22f, 50f, 22f)
        cubicTo(38f, 22f, 30f, 25f, 26f, 33f)
        close()
    }
    val Curl1 = Path().apply { moveTo(36f, 18f); cubicTo(40f, 14f, 46f, 14f, 48f, 18f) }
    val Curl2 = Path().apply { moveTo(48f, 18f); cubicTo(54f, 14f, 60f, 14f, 64f, 18f) }
    val HairSheen = Path().apply { moveTo(36f, 14f); cubicTo(44f, 11f, 56f, 11f, 64f, 14f) }
    val HairlineShadow = Path().apply { moveTo(31f, 24f); cubicTo(42f, 22f, 58f, 22f, 69f, 24f) }

    // Eyewear (standard & reading positions pre-baked)
    val GlassesLensL = Path().apply {
        addRoundRect(RoundRect(Rect(Offset(30.5f, 31f), Size(13f, 10f)), CornerRadius(3.5f, 3.5f)))
    }
    val GlassesLensR = Path().apply {
        addRoundRect(RoundRect(Rect(Offset(56.5f, 31f), Size(13f, 10f)), CornerRadius(3.5f, 3.5f)))
    }
    val GlassesBridge = Path().apply { moveTo(43.5f, 36f); cubicTo(47f, 34.5f, 53f, 34.5f, 56.5f, 36f) }
    val GlassesTempleL = Path().apply { moveTo(30.5f, 36f); lineTo(26f, 38f) }
    val GlassesTempleR = Path().apply { moveTo(69.5f, 36f); lineTo(74f, 38f) }
    val GlassesSlashL = Path().apply { moveTo(40.5f, 33f); lineTo(33.5f, 39f) }
    val GlassesSlashR = Path().apply { moveTo(66.5f, 33f); lineTo(59.5f, 39f) }

    val ReadingLensL = Path().apply {
        addRoundRect(RoundRect(Rect(Offset(30.5f, 33.5f), Size(13f, 8f)), CornerRadius(3.5f, 3.5f)))
    }
    val ReadingLensR = Path().apply {
        addRoundRect(RoundRect(Rect(Offset(56.5f, 33.5f), Size(13f, 8f)), CornerRadius(3.5f, 3.5f)))
    }
    val ReadingBridge = Path().apply { moveTo(43.5f, 37.5f); cubicTo(47f, 36f, 53f, 36f, 56.5f, 37.5f) }
    val ReadingTempleL = Path().apply { moveTo(30.5f, 37.5f); lineTo(26f, 39.5f) }
    val ReadingTempleR = Path().apply { moveTo(69.5f, 37.5f); lineTo(74f, 39.5f) }
    val ReadingSlashL = Path().apply { moveTo(40.5f, 35.5f); lineTo(33.5f, 39.5f) }
    val ReadingSlashR = Path().apply { moveTo(66.5f, 35.5f); lineTo(59.5f, 39.5f) }

    // Accessories
    val Beanie = Path().apply {
        moveTo(25f, 22f)
        cubicTo(25f, 8f, 36f, 3f, 50f, 3f)
        cubicTo(64f, 3f, 75f, 8f, 75f, 22f)
        cubicTo(65f, 18f, 35f, 18f, 25f, 22f)
        close()
    }
    val BeanieBrim = Path().apply { moveTo(23f, 22f); cubicTo(36f, 19f, 64f, 19f, 77f, 22f) }
}

private fun DrawScope.drawProceduralAvatar(
    config: AvatarConfig,
    stage: AgeStage,
    expression: Expression,
    palette: ProceduralAvatarPalette,
    isSeniorOrGray: Boolean,
    allowAdultFeatures: Boolean,
    allowGlasses: Boolean
) {
    // 1. Soft Portrait Backdrop Gradient
    drawCircle(
        brush = palette.backdropBrush,
        radius = 50f,
        center = AvatarPortraitGeometry.Center50
    )

    // 2. Layer 1: Back Hair Silhouette (Styles 3, 4, 5, 6, 7)
    if (stage != AgeStage.BABY) {
        drawBackHair(config.hairStyle, palette.hairDark18)
    }

    // 3. Layer 2: Sloped Shoulders, Outfit Collar, Neck & Chin Cast Shadow
    drawShouldersAndCollar(palette, stage)
    drawNeckAndShadow(palette, stage)

    // 4. Layer 3: Ears, Sculpted Head Silhouette & Soft Facial Shading
    drawEars(palette)
    drawHeadSilhouette(palette, stage)
    drawSkinShadingAndBlush(palette, config.facialFeature)

    // 5. Layer 4: Expressive Eyes, Eyebrows & Illustrated Nose
    drawNose(palette)
    drawEyes(expression, palette)
    drawEyebrows(expression, palette)

    // 6. Layer 5: Expressive Bezier Mouths
    drawMouth(expression, palette)

    // 7. Layer 6: Contoured Facial Hair (Strictly Gated to age >= 14)
    if (allowAdultFeatures && config.facialHair != null) {
        drawFacialHair(config.facialHair, palette)
    }

    // 8. Senior Wrinkle Contours (Crow's feet, Forehead & Laugh Lines)
    if (isSeniorOrGray) {
        drawSeniorWrinkles(palette)
    }

    // 9. Layer 7: Sculpted Front Hairstyles with Specular Sheen
    drawFrontHair(config.hairStyle, palette, stage)

    // 10. Layer 8: Eyewear
    if (allowGlasses && config.eyewear != null) {
        drawEyewear(config.eyewear)
    }

    // 11. Accessories
    config.accessoryId?.let { drawAccessory(it) }

    // 12. Crisp Inner Ring Border
    drawCircle(
        color = AvatarColors.InnerRing,
        radius = 49.25f,
        center = AvatarPortraitGeometry.Center50,
        style = AvatarPortraitGeometry.Stroke1_5
    )
}

private fun DrawScope.drawBackHair(hairStyle: Int, hairColor: Color) {
    when (hairStyle) {
        3 -> {
            drawPath(AvatarPortraitGeometry.LocsLeft, hairColor)
            drawPath(AvatarPortraitGeometry.LocsRight, hairColor)
        }
        4 -> drawPath(AvatarPortraitGeometry.BobBack, hairColor)
        5 -> {
            drawPath(AvatarPortraitGeometry.WavesLeft, hairColor)
            drawPath(AvatarPortraitGeometry.WavesRight, hairColor)
        }
        6 -> drawPath(AvatarPortraitGeometry.Puff, hairColor)
        7 -> drawPath(AvatarPortraitGeometry.AfroBack, hairColor)
    }
}

private fun DrawScope.drawShouldersAndCollar(palette: ProceduralAvatarPalette, stage: AgeStage) {
    drawPath(AvatarPortraitGeometry.Shoulders, palette.outfit)
    drawPath(path = AvatarPortraitGeometry.Shoulders, brush = palette.shoulderShadowBrush)

    if (stage == AgeStage.BABY) {
        drawPath(
            path = AvatarPortraitGeometry.OnesieBib,
            color = palette.outfitLight35,
            style = AvatarPortraitGeometry.Stroke2_4Round
        )
        drawCircle(AvatarColors.OnesieButtonWhite, radius = 1.3f, center = AvatarPortraitGeometry.OnesieBtn1)
        drawCircle(AvatarColors.OnesieButtonWhite, radius = 1.3f, center = AvatarPortraitGeometry.OnesieBtn2)
    } else {
        drawPath(
            path = AvatarPortraitGeometry.Collar,
            color = palette.outfitLight20,
            style = AvatarPortraitGeometry.Stroke2_2Round
        )
    }
}

private fun DrawScope.drawNeckAndShadow(palette: ProceduralAvatarPalette, stage: AgeStage) {
    drawPath(
        if (stage == AgeStage.BABY) AvatarPortraitGeometry.NeckBaby else AvatarPortraitGeometry.NeckAdult,
        palette.skin
    )
    drawPath(AvatarPortraitGeometry.ChinShadow, palette.skinDark20)
}

private fun DrawScope.drawEars(palette: ProceduralAvatarPalette) {
    drawPath(AvatarPortraitGeometry.LeftEar, palette.skin)
    drawPath(AvatarPortraitGeometry.LeftEarContour, palette.skinDark16, style = AvatarPortraitGeometry.Stroke1_2Round)
    drawPath(AvatarPortraitGeometry.RightEar, palette.skin)
    drawPath(AvatarPortraitGeometry.RightEarContour, palette.skinDark16, style = AvatarPortraitGeometry.Stroke1_2Round)
}

private fun DrawScope.drawHeadSilhouette(palette: ProceduralAvatarPalette, stage: AgeStage) {
    val head = when (stage) {
        AgeStage.BABY, AgeStage.CHILD -> AvatarPortraitGeometry.HeadBabyChild
        AgeStage.TEEN, AgeStage.ADULT -> AvatarPortraitGeometry.HeadTeenAdult
        AgeStage.SENIOR -> AvatarPortraitGeometry.HeadSenior
    }
    drawPath(head, palette.skin)
}

private fun DrawScope.drawSkinShadingAndBlush(palette: ProceduralAvatarPalette, facialFeature: Int?) {
    drawCircle(
        brush = palette.foreheadGlowBrush,
        radius = 22f,
        center = AvatarPortraitGeometry.ForeheadCenter
    )
    drawPath(
        path = AvatarPortraitGeometry.JawShadow,
        color = palette.skinDark10,
        style = AvatarPortraitGeometry.Stroke1_8Round
    )
    drawCircle(brush = palette.leftBlushBrush, radius = 8.5f, center = AvatarPortraitGeometry.BlushLeftCenter)
    drawCircle(brush = palette.rightBlushBrush, radius = 8.5f, center = AvatarPortraitGeometry.BlushRightCenter)

    when (facialFeature) {
        1, 4 -> {
            for (dot in AvatarPortraitGeometry.FreckleDots) {
                drawCircle(color = AvatarColors.Freckle, radius = 0.7f, center = dot)
            }
        }
        2 -> drawCircle(color = AvatarColors.BeautyMark, radius = 0.9f, center = AvatarPortraitGeometry.BeautyMarkCenter)
        3 -> {
            drawPath(AvatarPortraitGeometry.LeftDimple, palette.skinDark20, style = AvatarPortraitGeometry.Stroke1_1Round)
            drawPath(AvatarPortraitGeometry.RightDimple, palette.skinDark20, style = AvatarPortraitGeometry.Stroke1_1Round)
        }
    }
}

private fun DrawScope.drawNose(palette: ProceduralAvatarPalette) {
    drawPath(
        path = AvatarPortraitGeometry.Nose,
        color = palette.skinDark20,
        style = AvatarPortraitGeometry.Stroke1_4Round
    )
    drawCircle(
        color = palette.skinLight14,
        radius = 1.0f,
        center = AvatarPortraitGeometry.NoseTipCenter
    )
}

private fun DrawScope.drawEyes(expression: Expression, palette: ProceduralAvatarPalette) {
    if (expression == Expression.HAPPY) {
        drawPath(AvatarPortraitGeometry.HappyCrescentL, AvatarColors.DarkSlate, style = AvatarPortraitGeometry.Stroke2_4Round)
        drawPath(AvatarPortraitGeometry.HappyCrescentR, AvatarColors.DarkSlate, style = AvatarPortraitGeometry.Stroke2_4Round)
        drawPath(AvatarPortraitGeometry.HappyCreaseL, palette.skinDark18, style = AvatarPortraitGeometry.Stroke1_0Round)
        drawPath(AvatarPortraitGeometry.HappyCreaseR, palette.skinDark18, style = AvatarPortraitGeometry.Stroke1_0Round)
        return
    }

    drawPath(AvatarPortraitGeometry.LeftSclera, Color.White)
    drawPath(AvatarPortraitGeometry.RightSclera, Color.White)

    val irisRadius = if (expression == Expression.SURPRISED) 2.4f else 3.0f
    val pupilRadius = if (expression == Expression.SURPRISED) 1.5f else 1.8f

    drawCircle(AvatarColors.DarkSlate, radius = irisRadius, center = AvatarPortraitGeometry.EyeLeftCenter)
    drawCircle(AvatarColors.DeepPupil, radius = pupilRadius, center = AvatarPortraitGeometry.EyeLeftCenter)
    drawCircle(AvatarColors.DarkSlate, radius = irisRadius, center = AvatarPortraitGeometry.EyeRightCenter)
    drawCircle(AvatarColors.DeepPupil, radius = pupilRadius, center = AvatarPortraitGeometry.EyeRightCenter)

    drawCircle(Color.White, radius = 1.0f, center = AvatarPortraitGeometry.Catch1Left)
    drawCircle(Color.White, radius = 1.0f, center = AvatarPortraitGeometry.Catch1Right)
    drawCircle(AvatarColors.CatchlightSecondary, radius = 0.55f, center = AvatarPortraitGeometry.Catch2Left)
    drawCircle(AvatarColors.CatchlightSecondary, radius = 0.55f, center = AvatarPortraitGeometry.Catch2Right)

    when (expression) {
        Expression.ANGRY -> {
            drawPath(AvatarPortraitGeometry.AngryLashL, AvatarColors.DarkSlate, style = AvatarPortraitGeometry.Stroke2_2Round)
            drawPath(AvatarPortraitGeometry.AngryLashR, AvatarColors.DarkSlate, style = AvatarPortraitGeometry.Stroke2_2Round)
        }
        Expression.SAD -> {
            drawPath(AvatarPortraitGeometry.SadLashL, AvatarColors.DarkSlate, style = AvatarPortraitGeometry.Stroke2_0Round)
            drawPath(AvatarPortraitGeometry.SadLashR, AvatarColors.DarkSlate, style = AvatarPortraitGeometry.Stroke2_0Round)
            drawCircle(AvatarColors.TearDrop, radius = 0.9f, center = AvatarPortraitGeometry.TearLeft)
            drawCircle(AvatarColors.TearDrop, radius = 0.9f, center = AvatarPortraitGeometry.TearRight)
        }
        else -> {
            drawPath(AvatarPortraitGeometry.StdLashL, AvatarColors.DarkSlate, style = AvatarPortraitGeometry.Stroke1_8Round)
            drawPath(AvatarPortraitGeometry.StdLashR, AvatarColors.DarkSlate, style = AvatarPortraitGeometry.Stroke1_8Round)
        }
    }
}

private fun DrawScope.drawEyebrows(expression: Expression, palette: ProceduralAvatarPalette) {
    val left = when (expression) {
        Expression.HAPPY -> AvatarPortraitGeometry.HappyBrowL
        Expression.ANGRY -> AvatarPortraitGeometry.AngryBrowL
        Expression.SAD -> AvatarPortraitGeometry.SadBrowL
        Expression.SURPRISED -> AvatarPortraitGeometry.SurprisedBrowL
        Expression.NEUTRAL -> AvatarPortraitGeometry.NeutralBrowL
    }
    val right = when (expression) {
        Expression.HAPPY -> AvatarPortraitGeometry.HappyBrowR
        Expression.ANGRY -> AvatarPortraitGeometry.AngryBrowR
        Expression.SAD -> AvatarPortraitGeometry.SadBrowR
        Expression.SURPRISED -> AvatarPortraitGeometry.SurprisedBrowR
        Expression.NEUTRAL -> AvatarPortraitGeometry.NeutralBrowR
    }
    drawPath(left, palette.brow, style = AvatarPortraitGeometry.Stroke2_0Round)
    drawPath(right, palette.brow, style = AvatarPortraitGeometry.Stroke2_0Round)
}

private fun DrawScope.drawMouth(expression: Expression, palette: ProceduralAvatarPalette) {
    when (expression) {
        Expression.HAPPY -> {
            drawPath(AvatarPortraitGeometry.Grin, AvatarColors.GrinInterior)
            drawPath(AvatarPortraitGeometry.Teeth, Color.White)
            drawPath(AvatarPortraitGeometry.Tongue, AvatarColors.Tongue)
            drawPath(AvatarPortraitGeometry.TickLeft, palette.skinDark35, style = AvatarPortraitGeometry.Stroke1_4Round)
            drawPath(AvatarPortraitGeometry.TickRight, palette.skinDark35, style = AvatarPortraitGeometry.Stroke1_4Round)
        }
        Expression.SAD -> {
            drawPath(AvatarPortraitGeometry.Frown, palette.skinDark42, style = AvatarPortraitGeometry.Stroke1_8Round)
            drawPath(AvatarPortraitGeometry.FrownCornerL, palette.skinDark42, style = AvatarPortraitGeometry.Stroke1_4Round)
            drawPath(AvatarPortraitGeometry.FrownCornerR, palette.skinDark42, style = AvatarPortraitGeometry.Stroke1_4Round)
        }
        Expression.ANGRY -> {
            drawPath(AvatarPortraitGeometry.Scowl, palette.skinDark52, style = AvatarPortraitGeometry.Stroke2_0Round)
        }
        Expression.SURPRISED -> {
            drawPath(AvatarPortraitGeometry.OMouth, AvatarColors.SurprisedInterior)
            drawPath(AvatarPortraitGeometry.OMouth, palette.skinDark35, style = AvatarPortraitGeometry.Stroke1_4)
        }
        Expression.NEUTRAL -> {
            drawPath(AvatarPortraitGeometry.NeutralSmile, palette.skinDark42, style = AvatarPortraitGeometry.Stroke1_8Round)
            drawPath(AvatarPortraitGeometry.LowerLip, palette.skinDark18, style = AvatarPortraitGeometry.Stroke1_2Round)
        }
    }
}

private fun DrawScope.drawFacialHair(facialHair: FacialHairStyle, palette: ProceduralAvatarPalette) {
    when (facialHair) {
        FacialHairStyle.STUBBLE -> drawPath(AvatarPortraitGeometry.Stubble, palette.beardStubble)
        FacialHairStyle.MUSTACHE -> drawPath(AvatarPortraitGeometry.Mustache, palette.beard)
        FacialHairStyle.GOATEE -> {
            drawPath(AvatarPortraitGeometry.Mustache, palette.beard)
            drawPath(AvatarPortraitGeometry.ChinBeard, palette.beard)
        }
        FacialHairStyle.BEARD -> {
            drawPath(AvatarPortraitGeometry.FullBeard, palette.beard)
            drawPath(AvatarPortraitGeometry.Mustache, palette.beard)
        }
    }
}

private fun DrawScope.drawSeniorWrinkles(palette: ProceduralAvatarPalette) {
    drawPath(AvatarPortraitGeometry.Wrinkle1, palette.skinDark16, style = AvatarPortraitGeometry.Stroke1_0Round)
    drawPath(AvatarPortraitGeometry.Wrinkle2, palette.skinDark16, style = AvatarPortraitGeometry.Stroke1_0Round)
    drawPath(AvatarPortraitGeometry.LaughL, palette.skinDark16, style = AvatarPortraitGeometry.Stroke1_1Round)
    drawPath(AvatarPortraitGeometry.LaughR, palette.skinDark16, style = AvatarPortraitGeometry.Stroke1_1Round)
}

private fun DrawScope.drawFrontHair(
    hairStyle: Int,
    palette: ProceduralAvatarPalette,
    stage: AgeStage
) {
    if (stage == AgeStage.BABY) {
        drawPath(AvatarPortraitGeometry.BabyCurl, palette.hair, style = AvatarPortraitGeometry.Stroke2_2Round)
        drawCircle(palette.hair, radius = 0.8f, center = AvatarPortraitGeometry.BabyCurlDotL)
        drawCircle(palette.hair, radius = 0.8f, center = AvatarPortraitGeometry.BabyCurlDotR)
        return
    }

    when (hairStyle) {
        0 -> drawPath(AvatarPortraitGeometry.Buzz, palette.hair)
        1 -> {
            drawPath(AvatarPortraitGeometry.Quiff, palette.hair)
            drawPath(AvatarPortraitGeometry.QuiffSwoop, palette.hairLight12)
        }
        2 -> {
            drawPath(AvatarPortraitGeometry.Afro, palette.hair)
            drawCircle(palette.hairDark12, radius = 3.0f, center = AvatarPortraitGeometry.AfroCoil1, style = AvatarPortraitGeometry.Stroke1_2)
            drawCircle(palette.hairDark12, radius = 3.2f, center = AvatarPortraitGeometry.AfroCoil2, style = AvatarPortraitGeometry.Stroke1_2)
            drawCircle(palette.hairDark12, radius = 3.0f, center = AvatarPortraitGeometry.AfroCoil3, style = AvatarPortraitGeometry.Stroke1_2)
        }
        3 -> {
            drawPath(AvatarPortraitGeometry.LocsFront, palette.hair)
            for (part in AvatarPortraitGeometry.BraidParts) {
                drawPath(part, palette.hairDark20, style = AvatarPortraitGeometry.Stroke1_4Round)
            }
        }
        4 -> drawPath(AvatarPortraitGeometry.BobFront, palette.hair)
        5 -> {
            drawPath(AvatarPortraitGeometry.CrownCap, palette.hair)
            drawPath(AvatarPortraitGeometry.CurtainLeft, palette.hair)
            drawPath(AvatarPortraitGeometry.CurtainRight, palette.hair)
        }
        6 -> {
            drawPath(AvatarPortraitGeometry.Sleek, palette.hair)
            drawPath(AvatarPortraitGeometry.SwirlL, palette.hair, style = AvatarPortraitGeometry.Stroke1_2Round)
            drawPath(AvatarPortraitGeometry.SwirlR, palette.hair, style = AvatarPortraitGeometry.Stroke1_2Round)
        }
        7 -> {
            drawPath(AvatarPortraitGeometry.Crop, palette.hair)
            drawPath(AvatarPortraitGeometry.Curl1, palette.hairLight12, style = AvatarPortraitGeometry.Stroke1_6Round)
            drawPath(AvatarPortraitGeometry.Curl2, palette.hairLight12, style = AvatarPortraitGeometry.Stroke1_6Round)
        }
    }

    drawPath(
        path = AvatarPortraitGeometry.HairSheen,
        color = AvatarColors.SheenWhite,
        style = AvatarPortraitGeometry.Stroke2_4Round
    )
    drawPath(
        path = AvatarPortraitGeometry.HairlineShadow,
        color = palette.skinDark12,
        style = AvatarPortraitGeometry.Stroke1_0Round
    )
}

private fun DrawScope.drawEyewear(eyewear: EyewearStyle) {
    val isReading = eyewear == EyewearStyle.READING_GLASSES
    val frameColor = when (eyewear) {
        EyewearStyle.GLASSES -> AvatarColors.DarkSlate
        EyewearStyle.SUNGLASSES -> AvatarColors.SunglassesFrame
        EyewearStyle.READING_GLASSES -> AvatarColors.TortoiseFrame
    }
    val leftLens = if (isReading) AvatarPortraitGeometry.ReadingLensL else AvatarPortraitGeometry.GlassesLensL
    val rightLens = if (isReading) AvatarPortraitGeometry.ReadingLensR else AvatarPortraitGeometry.GlassesLensR
    val bridge = if (isReading) AvatarPortraitGeometry.ReadingBridge else AvatarPortraitGeometry.GlassesBridge
    val templeL = if (isReading) AvatarPortraitGeometry.ReadingTempleL else AvatarPortraitGeometry.GlassesTempleL
    val templeR = if (isReading) AvatarPortraitGeometry.ReadingTempleR else AvatarPortraitGeometry.GlassesTempleR
    val slashL = if (isReading) AvatarPortraitGeometry.ReadingSlashL else AvatarPortraitGeometry.GlassesSlashL
    val slashR = if (isReading) AvatarPortraitGeometry.ReadingSlashR else AvatarPortraitGeometry.GlassesSlashR

    if (eyewear == EyewearStyle.SUNGLASSES) {
        drawPath(leftLens, AvatarColors.SunglassesFill)
        drawPath(rightLens, AvatarColors.SunglassesFill)
    }
    drawPath(leftLens, frameColor, style = AvatarPortraitGeometry.Stroke1_8)
    drawPath(rightLens, frameColor, style = AvatarPortraitGeometry.Stroke1_8)
    drawPath(bridge, frameColor, style = AvatarPortraitGeometry.Stroke1_8Round)
    drawPath(templeL, frameColor, style = AvatarPortraitGeometry.Stroke1_5Round)
    drawPath(templeR, frameColor, style = AvatarPortraitGeometry.Stroke1_5Round)
    drawPath(slashL, AvatarColors.LensSlash, style = AvatarPortraitGeometry.Stroke1_3Round)
    drawPath(slashR, AvatarColors.LensSlash, style = AvatarPortraitGeometry.Stroke1_3Round)
}

private fun DrawScope.drawAccessory(accessoryId: Int) {
    when (accessoryId) {
        0 -> {
            drawPath(AvatarPortraitGeometry.Beanie, AvatarColors.BeanieBody)
            drawPath(AvatarPortraitGeometry.BeanieBrim, AvatarColors.BeanieBrim, style = AvatarPortraitGeometry.Stroke2_4Round)
        }
        1 -> {
            drawCircle(AvatarColors.EarringGold, radius = 1.6f, center = AvatarPortraitGeometry.EarringCenter)
            drawCircle(AvatarColors.EarringHighlight, radius = 0.6f, center = AvatarPortraitGeometry.EarringHighlight)
        }
        2 -> {
            drawCircle(AvatarColors.PinPetal, radius = 2.2f, center = AvatarPortraitGeometry.PinCenter)
            drawCircle(AvatarColors.PinCore, radius = 0.9f, center = AvatarPortraitGeometry.PinCenter)
        }
    }
}
