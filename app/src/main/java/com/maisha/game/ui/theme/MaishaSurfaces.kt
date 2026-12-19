package com.maisha.game.ui.theme

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.maisha.game.performance.PerformanceTier
import kotlin.math.PI
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Tactile surface material recipes for Maisha cards, buttons, sheets, and monuments.
 */
enum class MaishaSurface {
    /** Warm cardstock finish with subtle 64x64 procedural paper grain (~4% overlay). */
    PAPER,

    /** Glossy two-stop baked enamel gradient with a crisp specular upper highlight band. */
    ENAMEL,

    /** Translucent frosted glass with a 1dp luminous border (falls back to solid surface on LOW tier). */
    GLASS,

    /** Brushed horizontal/diagonal metallic bands suited for executive, vault, and VIP surfaces. */
    METAL,

    /** Mineral stone grain with subtle hairline flecks for tombstones, crests, and monuments. */
    STONE,

    /** Woven textile cross-thread sheen for warm character, wardrobe, and legacy panels. */
    CLOTH
}

/**
 * Twelve tileable abstract geometric surface motifs mapped across Maisha's 15 supported countries
 * and functional domains. Strictly geometric (never national flags, coats of arms, or religious symbols).
 */
enum class MaishaPatternType {
    CHEVRON,
    DIAMOND,
    WAVES,
    DOTS,
    LATTICE,
    BUNTING,
    WEAVE,
    STRIPES,
    HEX,
    SCALES,
    SUNBURST,
    CONTOUR_LINES
}

/**
 * Procedural pattern catalog and deterministic 15-country geometric motif mapping.
 */
object MaishaPatterns {

    private val countryPatternMap: Map<String, MaishaPatternType> = mapOf(
        "JP" to MaishaPatternType.WAVES,
        "MX" to MaishaPatternType.BUNTING,
        "IN" to MaishaPatternType.LATTICE,
        "KE" to MaishaPatternType.WEAVE,
        "NG" to MaishaPatternType.CHEVRON,
        "ZA" to MaishaPatternType.DIAMOND,
        "EG" to MaishaPatternType.HEX,
        "US" to MaishaPatternType.STRIPES,
        "CA" to MaishaPatternType.CONTOUR_LINES,
        "GB" to MaishaPatternType.DOTS,
        "FR" to MaishaPatternType.SCALES,
        "DE" to MaishaPatternType.LATTICE,
        "ID" to MaishaPatternType.SCALES,
        "PH" to MaishaPatternType.SUNBURST,
        "BR" to MaishaPatternType.SUNBURST
    )

    val mappedCountryCodes: Set<String> get() = countryPatternMap.keys

    fun patternForCountry(countryCode: String): MaishaPatternType =
        countryPatternMap[countryCode.uppercase()] ?: MaishaPatternType.CONTOUR_LINES
}

/**
 * Applies a Maisha material recipe ([PAPER], [ENAMEL], [GLASS], [METAL], [STONE], [CLOTH])
 * using `drawWithCache` so zero per-frame allocations occur during scroll or idle rendering.
 *
 * Includes:
 * - OKLab vertical tonal ramp (~+6% L top, ~-6% L bottom, contrast-clamped)
 * - 1dp inner top highlight (~35% white in light, ~14% white in dark)
 * - Soft inner bottom shadow
 * - Optional layered outer shadows (~12% ambient, ~18% key)
 * - Recipe finish (procedural 64x64 Overlay grain, glossy sheen, frosted rim, metal bands, cloth weave)
 */
@Composable
fun Modifier.surface(
    recipe: MaishaSurface,
    tone: Tone = Tone.NEUTRAL,
    cornerRadius: Dp = MaishaRadius.card,
    customBaseColor: Color? = null,
    borderColorOverride: Color? = null,
    includeOuterShadow: Boolean = true,
    pattern: MaishaPatternType? = null,
    patternAlpha: Float = 0.08f
): Modifier {
    val tokens = MaishaKitTheme.tokens
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    return maishaSurface(
        recipe = recipe,
        tone = tone,
        tokens = tokens,
        lowTier = lowTier,
        cornerRadius = cornerRadius,
        customBaseColor = customBaseColor,
        borderColorOverride = borderColorOverride,
        includeOuterShadow = includeOuterShadow,
        pattern = pattern,
        patternAlpha = patternAlpha
    )
}

/** Non-composable entry point when [MaishaKitTokens] and [lowTier] are already resolved. */
fun Modifier.maishaSurface(
    recipe: MaishaSurface,
    tone: Tone = Tone.NEUTRAL,
    tokens: MaishaKitTokens,
    lowTier: Boolean = false,
    cornerRadius: Dp = MaishaRadius.card,
    customBaseColor: Color? = null,
    borderColorOverride: Color? = null,
    includeOuterShadow: Boolean = true,
    pattern: MaishaPatternType? = null,
    patternAlpha: Float = 0.08f
): Modifier {
    val toneColors = tokens.resolve(tone)
    val baseContainer = customBaseColor ?: resolveRecipeBaseColor(recipe, tone, toneColors, tokens)
    val clampedPatternAlpha = patternAlpha.coerceIn(0.05f, 0.11f)
    val shape = RoundedCornerShape(cornerRadius)

    val clippedModifier = if (includeOuterShadow) this else this.clip(shape)

    return clippedModifier.drawWithCache {
        val radiusPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
        val corner = CornerRadius(radiusPx, radiusPx)
        val innerPath = Path().apply {
            addRoundRect(RoundRect(0f, 0f, size.width, size.height, corner))
        }

        val topColor = when (recipe) {
            MaishaSurface.ENAMEL -> baseContainer.shiftOklabLightness(if (tokens.isDark) 0.06f else 0.06f)
            MaishaSurface.METAL -> baseContainer.shiftOklabLightness(if (tokens.isDark) 0.07f else 0.06f)
            MaishaSurface.STONE -> baseContainer.shiftOklabLightness(if (tokens.isDark) 0.04f else 0.05f)
            else -> baseContainer.shiftOklabLightness(if (tokens.isDark) 0.05f else 0.06f)
        }
        val midColor = baseContainer
        val bottomColor = when (recipe) {
            MaishaSurface.ENAMEL -> baseContainer.shiftOklabLightness(if (tokens.isDark) -0.05f else -0.055f)
            MaishaSurface.METAL -> baseContainer.shiftOklabLightness(if (tokens.isDark) -0.07f else -0.065f)
            MaishaSurface.STONE -> baseContainer.shiftOklabLightness(if (tokens.isDark) -0.05f else -0.06f)
            else -> baseContainer.shiftOklabLightness(if (tokens.isDark) -0.045f else -0.05f)
        }

        val effectiveAlpha = if (recipe == MaishaSurface.GLASS && !lowTier) {
            if (tokens.isDark) 0.80f else 0.84f
        } else {
            1f
        }

        val mainBrush = when (recipe) {
            MaishaSurface.ENAMEL -> Brush.verticalGradient(
                0f to topColor.copy(alpha = effectiveAlpha),
                0.42f to midColor.copy(alpha = effectiveAlpha),
                1f to bottomColor.copy(alpha = effectiveAlpha)
            )
            MaishaSurface.METAL -> Brush.linearGradient(
                colorStops = arrayOf(
                    0.00f to topColor,
                    0.28f to bottomColor.shiftOklabLightness(if (tokens.isDark) 0.03f else 0.02f),
                    0.56f to topColor.shiftOklabLightness(if (tokens.isDark) 0.04f else 0.03f),
                    0.82f to midColor,
                    1.00f to bottomColor
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
            else -> Brush.verticalGradient(
                0f to topColor.copy(alpha = effectiveAlpha),
                1f to bottomColor.copy(alpha = effectiveAlpha)
            )
        }

        val grainBrush = if (!lowTier && (recipe == MaishaSurface.PAPER || recipe == MaishaSurface.STONE)) {
            SurfaceAssetCache.grainShaderBrush()
        } else {
            null
        }
        val weaveBrush = if (!lowTier && recipe == MaishaSurface.CLOTH) {
            val weaveTint = if (tokens.isDark) Color.White else tokens.inkPrimary
            SurfaceAssetCache.patternShaderBrush(MaishaPatternType.STRIPES, weaveTint, density = this.density)
        } else {
            null
        }
        val patternBrush = if (!lowTier && pattern != null) {
            val patternInk = if (tone == Tone.NEUTRAL) tokens.inkSecondary else toneColors.accent
            SurfaceAssetCache.patternShaderBrush(pattern, patternInk, density = this.density)
        } else {
            null
        }

        val enamelHighlightBrush = if (recipe == MaishaSurface.ENAMEL) {
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = if (tokens.isDark) 0.12f else 0.34f),
                0.42f to Color.White.copy(alpha = 0f),
                endY = size.height * 0.45f
            )
        } else {
            null
        }

        val rimStrokePx = 1.dp.toPx()
        val topHighlightColor = when {
            recipe == MaishaSurface.GLASS && !lowTier -> Color.White.copy(alpha = if (tokens.isDark) 0.24f else 0.65f)
            tokens.isDark -> Color.White.copy(alpha = 0.14f)
            else -> Color.White.copy(alpha = 0.35f)
        }
        val bottomInnerShadowBrush = Brush.verticalGradient(
            0f to Color.Transparent,
            1f to Color.Black.copy(alpha = if (tokens.isDark) 0.22f else 0.08f),
            startY = (size.height - 6.dp.toPx()).coerceAtLeast(0f),
            endY = size.height
        )
        val borderColor = borderColorOverride ?: when (recipe) {
            MaishaSurface.GLASS -> if (tokens.isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.72f)
            MaishaSurface.METAL -> if (tone == Tone.NEUTRAL) tokens.outlineStrong else toneColors.border
            MaishaSurface.STONE -> tokens.outlineStrong
            else -> if (tone == Tone.NEUTRAL) tokens.hairline else toneColors.border
        }

        val ambientColor = Color.Black.copy(alpha = if (tokens.isDark) 0.22f else 0.12f)
        val keyColor = Color.Black.copy(alpha = if (tokens.isDark) 0.28f else 0.18f)
        val ambientPadPx = 1.5.dp.toPx()
        val keyOffsetYPx = 2.dp.toPx()
        val keyInsetPx = 0.5.dp.toPx()

        onDrawBehind {
            if (includeOuterShadow && !lowTier) {
                drawRoundRect(
                    color = ambientColor,
                    topLeft = Offset(-ambientPadPx * 0.25f, ambientPadPx * 0.5f),
                    size = Size(size.width + ambientPadPx * 0.5f, size.height + ambientPadPx * 0.75f),
                    cornerRadius = corner
                )
                drawRoundRect(
                    color = keyColor,
                    topLeft = Offset(keyInsetPx, keyOffsetYPx),
                    size = Size((size.width - keyInsetPx * 2f).coerceAtLeast(1f), size.height),
                    cornerRadius = corner
                )
            }

            clipPath(innerPath) {
                drawRect(brush = mainBrush)

                if (enamelHighlightBrush != null) {
                    drawRect(
                        brush = enamelHighlightBrush,
                        size = Size(size.width, size.height * 0.45f)
                    )
                }

                if (weaveBrush != null) {
                    drawRect(brush = weaveBrush, alpha = if (tokens.isDark) 0.032f else 0.028f)
                }

                if (patternBrush != null) {
                    drawRect(brush = patternBrush, alpha = clampedPatternAlpha)
                }

                if (grainBrush != null) {
                    val grainAlpha = if (recipe == MaishaSurface.STONE) 0.06f else 0.04f
                    drawRect(
                        brush = grainBrush,
                        alpha = grainAlpha,
                        blendMode = BlendMode.Overlay
                    )
                }

                // Soft inner bottom shadow
                drawRect(
                    brush = bottomInnerShadowBrush,
                    topLeft = Offset(0f, (size.height - 6.dp.toPx()).coerceAtLeast(0f)),
                    size = Size(size.width, 6.dp.toPx().coerceAtMost(size.height))
                )

                // Crisp 1dp inner top highlight
                drawLine(
                    color = topHighlightColor,
                    start = Offset(radiusPx * 0.35f, rimStrokePx * 0.6f),
                    end = Offset(size.width - radiusPx * 0.35f, rimStrokePx * 0.6f),
                    strokeWidth = rimStrokePx
                )
            }

            if (borderColor != Color.Transparent) {
                drawRoundRect(
                    color = borderColor,
                    cornerRadius = corner,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }
    }
}

/**
 * Overlays one of the 12 tileable vector [MaishaPatternType] shaders at 6–10% opacity
 * (static/omitted behind small text unless backed by a scrim or on [PerformanceTier.LOW]).
 */
@Composable
fun Modifier.maishaPattern(
    pattern: MaishaPatternType,
    tint: Color = MaishaKitTheme.tokens.inkSecondary,
    alpha: Float = 0.08f,
    cornerRadius: Dp = 0.dp
): Modifier {
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    if (lowTier) return this
    val clampedAlpha = alpha.coerceIn(0.05f, 0.11f)
    return drawWithCache {
        val shaderBrush = SurfaceAssetCache.patternShaderBrush(pattern, tint, density = this.density)
        val radiusPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
        val corner = CornerRadius(radiusPx, radiusPx)
        val path = if (radiusPx > 0f) {
            Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, corner)) }
        } else {
            null
        }
        onDrawBehind {
            if (path != null) {
                clipPath(path) {
                    drawRect(brush = shaderBrush, alpha = clampedAlpha)
                }
            } else {
                drawRect(brush = shaderBrush, alpha = clampedAlpha)
            }
        }
    }
}

private fun resolveRecipeBaseColor(
    recipe: MaishaSurface,
    tone: Tone,
    toneColors: ToneColors,
    tokens: MaishaKitTokens
): Color = when (recipe) {
    MaishaSurface.PAPER -> {
        if (tone == Tone.NEUTRAL) tokens.surface else lerp(tokens.surface, toneColors.container, 0.42f)
    }
    MaishaSurface.ENAMEL -> {
        if (tone == Tone.NEUTRAL) tokens.surfaceElevated else lerp(tokens.surface, toneColors.container, 0.68f)
    }
    MaishaSurface.GLASS -> {
        if (tone == Tone.NEUTRAL) tokens.surface else lerp(tokens.surface, toneColors.container, 0.40f)
    }
    MaishaSurface.METAL -> {
        if (tone == Tone.NEUTRAL) {
            if (tokens.isDark) Color(0xFF2E2A26) else Color(0xFFE7E2D8)
        } else {
            lerp(
                if (tokens.isDark) Color(0xFF2E2A26) else Color(0xFFE7E2D8),
                toneColors.container,
                0.35f
            )
        }
    }
    MaishaSurface.STONE -> {
        if (tokens.isDark) Color(0xFF252320) else Color(0xFFE8E2D6)
    }
    MaishaSurface.CLOTH -> {
        if (tone == Tone.NEUTRAL) tokens.surfaceElevated else lerp(tokens.surfaceElevated, toneColors.container, 0.48f)
    }
}

/**
 * Computes perceptually uniform OKLab lightness shift on any sRGB [Color],
 * preserving hue & chroma smoothly without harsh clipping.
 */
fun Color.shiftOklabLightness(deltaL: Float): Color {
    val aRgb = alpha
    val rLin = srgbToLinear(red)
    val gLin = srgbToLinear(green)
    val bLin = srgbToLinear(blue)

    val l = cbrt(0.41222147f * rLin + 0.53633255f * gLin + 0.05144599f * bLin)
    val m = cbrt(0.21190350f * rLin + 0.68069955f * gLin + 0.10739696f * bLin)
    val s = cbrt(0.08830246f * rLin + 0.28171884f * gLin + 0.62997870f * bLin)

    val okL = (0.21045426f * l + 0.79361779f * m - 0.00407205f * s + deltaL).coerceIn(0f, 1f)
    val okA = 1.97799850f * l - 2.42859220f * m + 0.45059371f * s
    val okB = 0.02590404f * l + 0.78277177f * m - 0.80867577f * s

    val l2 = (okL + 0.39633778f * okA + 0.21580376f * okB).let { it * it * it }
    val m2 = (okL - 0.10556135f * okA - 0.06385417f * okB).let { it * it * it }
    val s2 = (okL - 0.08948418f * okA - 1.29148555f * okB).let { it * it * it }

    val rOut = linearToSrgb((+4.07674166f * l2 - 3.30771159f * m2 + 0.23096993f * s2).coerceIn(0f, 1f))
    val gOut = linearToSrgb((-1.26843800f * l2 + 2.60975740f * m2 - 0.34131940f * s2).coerceIn(0f, 1f))
    val bOut = linearToSrgb((-0.00419609f * l2 - 0.70341861f * m2 + 1.70761470f * s2).coerceIn(0f, 1f))

    return Color(red = rOut, green = gOut, blue = bOut, alpha = aRgb)
}

private fun srgbToLinear(c: Float): Float =
    if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)

private fun linearToSrgb(c: Float): Float =
    if (c <= 0.0031308f) c * 12.92f else 1.055f * c.pow(1f / 2.4f) - 0.055f

/**
 * In-memory procedural cache for the single 64x64 paper/stone noise tile and
 * 12 vector pattern tile shaders (zero bundled binary assets, zero DrawScope hot-path allocs).
 */
object SurfaceAssetCache {

    @Volatile
    private var cachedGrainBitmap: ImageBitmap? = null

    @Volatile
    private var cachedGrainBrush: ShaderBrush? = null

    private val patternCache = LruCache<Long, ShaderBrush>(32)

    fun grainImageBitmap(): ImageBitmap {
        cachedGrainBitmap?.let { return it }
        synchronized(this) {
            cachedGrainBitmap?.let { return it }
            val size = 64
            val pixels = IntArray(size * size)
            var state = 0x9E3779B97F4A7C15UL.toLong()
            for (i in pixels.indices) {
                state = state xor (state shl 13)
                state = state xor (state ushr 7)
                state = state xor (state shl 17)
                // Centered organic grain around neutral mid-grey with subtle contrast speckles
                val n = ((state ushr 16) and 0xFFL).toInt()
                val lum = 104 + ((n * 48) shr 8) // 104..152 soft grey range for Overlay blend
                pixels[i] = (0xFF shl 24) or (lum shl 16) or (lum shl 8) or lum
            }
            val androidBmp = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
            val img = androidBmp.asImageBitmap()
            cachedGrainBitmap = img
            return img
        }
    }

    fun grainShaderBrush(): ShaderBrush {
        cachedGrainBrush?.let { return it }
        synchronized(this) {
            cachedGrainBrush?.let { return it }
            val shader = ImageShader(
                image = grainImageBitmap(),
                tileModeX = TileMode.Repeated,
                tileModeY = TileMode.Repeated
            )
            val brush = ShaderBrush(shader)
            cachedGrainBrush = brush
            return brush
        }
    }

    fun patternShaderBrush(
        type: MaishaPatternType,
        tint: Color,
        density: Float = 2f
    ): ShaderBrush {
        val bucketDensity = (density * 10f).roundToInt().coerceIn(10, 45)
        val opaqueTint = tint.copy(alpha = 1f)
        val key = (type.ordinal.toLong() shl 48) xor
            (opaqueTint.toArgb().toLong() and 0xFFFFFFFFL) xor
            (bucketDensity.toLong() shl 32)
        synchronized(patternCache) {
            patternCache.get(key)?.let { return it }
        }
        val tileBitmap = renderPatternTileBitmap(type, opaqueTint, bucketDensity / 10f)
        val brush = ShaderBrush(
            ImageShader(
                image = tileBitmap,
                tileModeX = TileMode.Repeated,
                tileModeY = TileMode.Repeated
            )
        )
        synchronized(patternCache) {
            patternCache.put(key, brush)
        }
        return brush
    }

    private fun renderPatternTileBitmap(
        type: MaishaPatternType,
        tint: Color,
        density: Float
    ): ImageBitmap {
        val tileDp = 24f
        val px = (tileDp * density).roundToInt().coerceIn(24, 128)
        val bitmap = ImageBitmap(px, px)
        val canvas = Canvas(bitmap)
        val scope = CanvasDrawScope()
        scope.draw(
            density = Density(density),
            layoutDirection = LayoutDirection.Ltr,
            canvas = canvas,
            size = Size(px.toFloat(), px.toFloat())
        ) {
            drawPatternTile(type, tint)
        }
        return bitmap
    }

    private fun DrawScope.drawPatternTile(type: MaishaPatternType, tint: Color) {
        val w = size.width
        val h = size.height
        val strokeWidth = (w * 0.065f).coerceAtLeast(1.2f)
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)

        when (type) {
            MaishaPatternType.CHEVRON -> {
                val p = Path().apply {
                    moveTo(0f, h * 0.35f)
                    lineTo(w * 0.5f, 0f)
                    lineTo(w, h * 0.35f)
                    moveTo(0f, h * 0.85f)
                    lineTo(w * 0.5f, h * 0.5f)
                    lineTo(w, h * 0.85f)
                }
                drawPath(p, tint, style = stroke)
            }
            MaishaPatternType.DIAMOND -> {
                val p = Path().apply {
                    moveTo(w * 0.5f, 0f)
                    lineTo(w, h * 0.5f)
                    lineTo(w * 0.5f, h)
                    lineTo(0f, h * 0.5f)
                    close()
                }
                drawPath(p, tint, style = stroke)
                drawCircle(tint, radius = strokeWidth * 1.1f, center = Offset(w * 0.5f, h * 0.5f))
            }
            MaishaPatternType.WAVES -> {
                val wave = Path().apply {
                    moveTo(0f, h * 0.35f)
                    cubicTo(w * 0.25f, h * 0.12f, w * 0.25f, h * 0.58f, w * 0.5f, h * 0.35f)
                    cubicTo(w * 0.75f, h * 0.12f, w * 0.75f, h * 0.58f, w, h * 0.35f)
                    moveTo(0f, h * 0.85f)
                    cubicTo(w * 0.25f, h * 0.62f, w * 0.25f, h * 1.08f, w * 0.5f, h * 0.85f)
                    cubicTo(w * 0.75f, h * 0.62f, w * 0.75f, h * 1.08f, w, h * 0.85f)
                }
                drawPath(wave, tint, style = stroke)
            }
            MaishaPatternType.DOTS -> {
                val r = strokeWidth * 1.25f
                drawCircle(tint, r, center = Offset(w * 0.25f, h * 0.25f))
                drawCircle(tint, r, center = Offset(w * 0.75f, h * 0.75f))
                drawCircle(tint.copy(alpha = 0.5f), r * 0.7f, center = Offset(w * 0.75f, h * 0.25f))
                drawCircle(tint.copy(alpha = 0.5f), r * 0.7f, center = Offset(w * 0.25f, h * 0.75f))
            }
            MaishaPatternType.LATTICE -> {
                drawLine(tint, Offset(0f, 0f), Offset(w, h), strokeWidth)
                drawLine(tint, Offset(w, 0f), Offset(0f, h), strokeWidth)
                drawRect(tint.copy(alpha = 0.5f), Offset(w * 0.35f, h * 0.35f), Size(w * 0.3f, h * 0.3f), style = stroke)
            }
            MaishaPatternType.BUNTING -> {
                val p = Path().apply {
                    moveTo(0f, h * 0.12f)
                    lineTo(w * 0.5f, h * 0.45f)
                    lineTo(w, h * 0.12f)
                    close()
                    moveTo(0f, h * 0.62f)
                    lineTo(w * 0.5f, h * 0.95f)
                    lineTo(w, h * 0.62f)
                    close()
                }
                drawPath(p, tint, style = stroke)
                drawLine(tint, Offset(0f, h * 0.12f), Offset(w, h * 0.12f), strokeWidth)
                drawLine(tint, Offset(0f, h * 0.62f), Offset(w, h * 0.62f), strokeWidth)
            }
            MaishaPatternType.WEAVE -> {
                drawRect(tint, Offset(w * 0.08f, h * 0.15f), Size(w * 0.38f, h * 0.2f), style = stroke)
                drawRect(tint, Offset(w * 0.54f, h * 0.65f), Size(w * 0.38f, h * 0.2f), style = stroke)
                drawRect(tint, Offset(w * 0.65f, h * 0.08f), Size(w * 0.2f, h * 0.38f), style = stroke)
                drawRect(tint, Offset(w * 0.15f, h * 0.54f), Size(w * 0.2f, h * 0.38f), style = stroke)
            }
            MaishaPatternType.STRIPES -> {
                drawLine(tint, Offset(0f, h), Offset(w, 0f), strokeWidth)
                drawLine(tint, Offset(-w * 0.5f, h * 0.5f), Offset(w * 0.5f, -h * 0.5f), strokeWidth)
                drawLine(tint, Offset(w * 0.5f, h * 1.5f), Offset(w * 1.5f, h * 0.5f), strokeWidth)
            }
            MaishaPatternType.HEX -> {
                val cx = w * 0.5f
                val cy = h * 0.5f
                val r = w * 0.38f
                val p = Path()
                for (i in 0 until 6) {
                    val angle = (PI / 3.0) * i
                    val x = cx + r * cos(angle).toFloat()
                    val y = cy + r * sin(angle).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
                drawPath(p, tint, style = stroke)
            }
            MaishaPatternType.SCALES -> {
                drawCircle(tint, radius = w * 0.48f, center = Offset(w * 0.5f, 0f), style = stroke)
                drawCircle(tint, radius = w * 0.48f, center = Offset(0f, h * 0.5f), style = stroke)
                drawCircle(tint, radius = w * 0.48f, center = Offset(w, h * 0.5f), style = stroke)
                drawCircle(tint, radius = w * 0.48f, center = Offset(w * 0.5f, h), style = stroke)
            }
            MaishaPatternType.SUNBURST -> {
                val cx = w * 0.5f
                val cy = h * 0.5f
                val r = w * 0.44f
                for (i in 0 until 8) {
                    val a = (PI / 4.0) * i
                    drawLine(
                        color = tint,
                        start = Offset(cx + (r * 0.35f) * cos(a).toFloat(), cy + (r * 0.35f) * sin(a).toFloat()),
                        end = Offset(cx + r * cos(a).toFloat(), cy + r * sin(a).toFloat()),
                        strokeWidth = strokeWidth
                    )
                }
                drawCircle(tint, radius = w * 0.12f, center = Offset(cx, cy), style = stroke)
            }
            MaishaPatternType.CONTOUR_LINES -> {
                val p = Path().apply {
                    moveTo(0f, h * 0.25f)
                    quadraticTo(w * 0.5f, h * 0.05f, w, h * 0.25f)
                    moveTo(0f, h * 0.72f)
                    quadraticTo(w * 0.5f, h * 0.92f, w, h * 0.72f)
                }
                drawPath(p, tint, style = stroke)
            }
        }
    }
}
