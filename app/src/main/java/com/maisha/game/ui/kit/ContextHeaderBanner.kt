package com.maisha.game.ui.kit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import com.maisha.game.R
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaContext
import com.maisha.game.ui.theme.MaishaContextPalette
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.maishaPattern
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private class ContextBannerDrawScratch {
    val primaryPath = Path()
    val secondaryPath = Path()
    val accentPath = Path()
}

private val ROUTE_DASH_EFFECT = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

/**
 * Shared scroll-collapse coordinator for [ContextHeaderBanner], collapsing smoothly on upward
 * scroll before child lists advance so short and long bodies alike never fight scroll bounds.
 */
@Stable
class ContextBannerCollapseState(
    val collapseRangePx: Float
) {
    var scrollOffsetPx by mutableFloatStateOf(0f)
        internal set

    fun createNestedScroll(isAtTop: () -> Boolean): NestedScrollConnection =
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f && scrollOffsetPx < collapseRangePx) {
                    val next = (scrollOffsetPx - available.y).coerceIn(0f, collapseRangePx)
                    val delta = next - scrollOffsetPx
                    scrollOffsetPx = next
                    return Offset(0f, -delta)
                }
                if (available.y > 0f && isAtTop() && scrollOffsetPx > 0f) {
                    val next = (scrollOffsetPx - available.y).coerceIn(0f, collapseRangePx)
                    val delta = scrollOffsetPx - next
                    scrollOffsetPx = next
                    return Offset(0f, delta)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (available.y > 0f && isAtTop() && scrollOffsetPx > 0f) {
                    val next = (scrollOffsetPx - available.y).coerceIn(0f, collapseRangePx)
                    val delta = scrollOffsetPx - next
                    scrollOffsetPx = next
                    return Offset(0f, delta)
                }
                return Offset.Zero
            }
        }
}

@Composable
fun rememberContextBannerCollapseState(
    collapseRange: Dp = 64.dp
): ContextBannerCollapseState {
    val density = LocalDensity.current
    val collapseRangePx = with(density) { collapseRange.toPx() }.coerceAtLeast(1f)
    return remember(collapseRangePx) { ContextBannerCollapseState(collapseRangePx) }
}

/**
 * Collapsible 96–112dp Canvas header banner for [MaishaContext]-themed sheets, tab hero
 * strips, and top-level destinations.
 *
 * Features a 3-layer scroll-driven parallax backdrop (`back`, `mid`, `front` strata) that
 * smoothly collapses into a compact title bar while preserving >= 4.5:1 foreground text
 * contrast via a directional tonal scrim. Automatically falls back to a static single-pass
 * composition with zero parallax or glow overlays on [PerformanceTier.LOW] and
 * [LocalReducedMotion].
 */
@Composable
fun ContextHeaderBanner(
    context: MaishaContext,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    scrollOffsetPx: Float = 0f,
    collapseRangePx: Float = 140f,
    expandedHeight: Dp = 96.dp,
    collapsedHeight: Dp = 56.dp,
    darkTheme: Boolean = MaishaKitTheme.tokens.isDark,
    onBack: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null
) {
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    val reducedMotion = LocalReducedMotion.current
    val staticMode = lowTier || reducedMotion
    val palette = context.palette(darkTheme)
    val safeRange = collapseRangePx.coerceAtLeast(1f)
    val rawCollapse = (scrollOffsetPx / safeRange).coerceIn(0f, 1f)
    val collapse = if (staticMode) if (rawCollapse >= 0.5f) 1f else 0f else rawCollapse
    val parallaxPx = if (staticMode) 0f else scrollOffsetPx.coerceIn(0f, safeRange * 1.5f)

    val targetMinHeight = lerp(expandedHeight, collapsedHeight, collapse)
    val verticalPadding = lerp(12.dp, 6.dp, collapse)
    val subtitleAlpha = (1f - (collapse / 0.65f)).coerceIn(0f, 1f)
    val medallionScale = lerp(1f, 0.80f, collapse)
    val titleStyle = if (collapse > 0.65f) {
        MaterialTheme.typography.titleMedium
    } else {
        MaterialTheme.typography.titleLarge
    }

    val bannerBrush = remember(palette.bannerStart, palette.bannerEnd) {
        Brush.linearGradient(listOf(palette.bannerStart, palette.bannerEnd))
    }
    val scrimBrush = remember(palette.scrimWash) {
        Brush.horizontalGradient(
            0.0f to palette.scrimWash,
            0.66f to palette.scrimWash.copy(alpha = 0.78f),
            1.0f to palette.scrimWash.copy(alpha = 0.12f)
        )
    }
    val neonGlowBrush = remember(palette.edgeGlow, context, darkTheme) {
        if (!darkTheme && context != MaishaContext.CRIME) null
        else Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to palette.edgeGlow.copy(alpha = if (context == MaishaContext.CRIME) 0.24f else 0.16f),
                0.7f to palette.edgeGlow.copy(alpha = 0.05f),
                1.0f to Color.Transparent
            )
        )
    }
    val drawScratch = remember { ContextBannerDrawScratch() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = targetMinHeight)
            .clipToBounds()
            .background(bannerBrush)
            .maishaPattern(
                pattern = context.pattern,
                tint = palette.secondaryAccent,
                alpha = if (lowTier) 0.04f else 0.08f
            )
    ) {
        // Parallax Canvas artwork (3 layers: back, mid, front)
        Canvas(
            modifier = Modifier.matchParentSize()
        ) {
            if (!lowTier && neonGlowBrush != null) {
                drawRect(brush = neonGlowBrush)
            }

            val backShiftY = -parallaxPx * 0.14f
            val midShiftY = -parallaxPx * 0.32f
            val frontShiftY = -parallaxPx * 0.50f

            // Layer 1: Back horizon / atmospheric backdrop
            translate(left = -parallaxPx * 0.05f, top = backShiftY) {
                drawContextBackLayer(context, palette, drawScratch)
            }
            // Layer 2: Mid structural / architectural silhouette
            translate(left = parallaxPx * 0.08f, top = midShiftY) {
                drawContextMidLayer(context, palette, drawScratch)
            }
            // Layer 3: Front crisp foreground accent & highlights
            translate(left = -parallaxPx * 0.12f, top = frontShiftY) {
                drawContextFrontLayer(context, palette, drawScratch, lowTier)
            }

            // Directional scrim ensuring >= 4.5:1 contrast under leading typography & medallion
            drawRect(brush = scrimBrush)

            // Crisp bottom rim highlight (stronger amber neon edge on Crime dark variant)
            val rimAlpha = when {
                context == MaishaContext.CRIME && darkTheme -> 0.80f
                context == MaishaContext.CRIME -> 0.55f
                darkTheme -> 0.38f
                else -> 0.24f
            }
            val rimStroke = if (context == MaishaContext.CRIME && darkTheme) 2.dp.toPx() else 1.25.dp.toPx()
            drawLine(
                color = palette.edgeGlow.copy(alpha = rimAlpha),
                start = Offset(0f, size.height - rimStroke * 0.5f),
                end = Offset(size.width, size.height - rimStroke * 0.5f),
                strokeWidth = rimStroke
            )
            if (context == MaishaContext.CRIME && darkTheme && !lowTier) {
                drawLine(
                    color = palette.edgeGlow.copy(alpha = 0.32f),
                    start = Offset(0f, 1.dp.toPx()),
                    end = Offset(size.width, 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.CenterStart)
                .padding(
                    start = if (onBack != null) 4.dp else 18.dp,
                    end = if (onDismiss != null) 6.dp else 16.dp,
                    top = verticalPadding,
                    bottom = verticalPadding
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.content_desc_back),
                        tint = palette.onBanner
                    )
                }
            }

            if (leadingIcon != null) {
                Medallion(
                    icon = leadingIcon,
                    size = MedallionSize.MD,
                    shape = context.medallionShape,
                    tone = context.medallionTone,
                    modifier = Modifier.graphicsLayer {
                        scaleX = medallionScale
                        scaleY = medallionScale
                    }
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    style = titleStyle,
                    fontWeight = FontWeight.Bold,
                    color = palette.onBanner,
                    maxLines = if (collapse > 0.65f) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
                if (!subtitle.isNullOrBlank() && collapse < 0.72f) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onBannerMuted,
                        maxLines = if (collapse < 0.35f) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.alpha(subtitleAlpha)
                    )
                }
            }

            if (trailingContent != null) {
                trailingContent()
            }

            if (onDismiss != null) {
                val closeCd = stringResource(R.string.btn_close)
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = closeCd }
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(Color.White.copy(alpha = 0.14f), CircleShape)
                            .border(1.dp, palette.onBanner.copy(alpha = 0.28f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = closeCd,
                            tint = palette.onBanner,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawContextBackLayer(
    context: MaishaContext,
    palette: MaishaContextPalette,
    scratch: ContextBannerDrawScratch
) {
    val w = size.width
    val h = size.height
    val tint = palette.secondaryAccent
    when (context) {
        MaishaContext.HEALTH -> {
            // Soft clinical concentric aura waves (explicitly no red cross)
            drawCircle(
                color = tint.copy(alpha = 0.11f),
                radius = h * 0.68f,
                center = Offset(w * 0.86f, h * 0.48f)
            )
            drawCircle(
                color = tint.copy(alpha = 0.08f),
                radius = h * 0.45f,
                center = Offset(w * 0.86f, h * 0.48f)
            )
        }
        MaishaContext.CAREER, MaishaContext.BUSINESS -> {
            // Fine structural blueprint grid
            val step = h * 0.28f
            var x = w * 0.42f
            while (x < w) {
                drawLine(
                    color = tint.copy(alpha = 0.11f),
                    start = Offset(x, 0f),
                    end = Offset(x, h),
                    strokeWidth = 1.dp.toPx()
                )
                x += step
            }
            var y = step
            while (y < h) {
                drawLine(
                    color = tint.copy(alpha = 0.10f),
                    start = Offset(w * 0.40f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
                y += step
            }
        }
        MaishaContext.FINANCE -> {
            // Diagonal ledger bands and subtle upward vault arc
            scratch.primaryPath.apply {
                rewind()
                moveTo(w * 0.48f, h)
                quadraticTo(w * 0.72f, h * 0.22f, w * 1.02f, h * 0.18f)
                lineTo(w * 1.02f, h)
                close()
            }
            drawPath(scratch.primaryPath, tint.copy(alpha = 0.10f))
        }
        MaishaContext.ROMANCE -> {
            drawCircle(
                color = tint.copy(alpha = 0.12f),
                radius = h * 0.72f,
                center = Offset(w * 0.82f, h * 0.35f)
            )
            drawCircle(
                color = tint.copy(alpha = 0.08f),
                radius = h * 0.42f,
                center = Offset(w * 0.65f, h * 0.75f)
            )
        }
        MaishaContext.CRIME -> {
            // Distant nocturnal skyline silhouettes
            val heights = floatArrayOf(0.45f, 0.70f, 0.52f, 0.82f, 0.60f, 0.75f, 0.50f)
            val blockW = (w * 0.55f) / heights.size
            heights.forEachIndexed { i, hf ->
                val bx = w * 0.45f + i * blockW
                val bh = h * hf
                drawRect(
                    color = Color.Black.copy(alpha = 0.28f),
                    topLeft = Offset(bx, h - bh),
                    size = Size(blockW * 0.84f, bh)
                )
            }
        }
        MaishaContext.PRISON -> {
            // Concrete block ashlar seams
            val rows = 3
            val rowH = h / rows
            for (r in 1 until rows) {
                drawLine(
                    color = tint.copy(alpha = 0.14f),
                    start = Offset(0f, r * rowH),
                    end = Offset(w, r * rowH),
                    strokeWidth = 1.dp.toPx()
                )
            }
            for (r in 0 until rows) {
                val offset = if (r % 2 == 0) 0f else w * 0.09f
                var sx = w * 0.38f + offset
                while (sx < w) {
                    drawLine(
                        color = tint.copy(alpha = 0.12f),
                        start = Offset(sx, r * rowH),
                        end = Offset(sx, (r + 1) * rowH),
                        strokeWidth = 1.dp.toPx()
                    )
                    sx += w * 0.18f
                }
            }
        }
        MaishaContext.EDUCATION -> {
            // Orthographic graph paper grid
            val cell = h * 0.22f
            var gx = w * 0.35f
            while (gx < w) {
                drawLine(
                    color = tint.copy(alpha = 0.13f),
                    start = Offset(gx, 0f),
                    end = Offset(gx, h),
                    strokeWidth = 0.8.dp.toPx()
                )
                gx += cell
            }
            var gy = cell
            while (gy < h) {
                drawLine(
                    color = tint.copy(alpha = 0.13f),
                    start = Offset(w * 0.35f, gy),
                    end = Offset(w, gy),
                    strokeWidth = 0.8.dp.toPx()
                )
                gy += cell
            }
        }
        MaishaContext.LEISURE -> {
            // Setting sunset solar disc
            drawCircle(
                color = tint.copy(alpha = 0.22f),
                radius = h * 0.42f,
                center = Offset(w * 0.84f, h * 0.56f)
            )
            drawCircle(
                color = tint.copy(alpha = 0.12f),
                radius = h * 0.65f,
                center = Offset(w * 0.84f, h * 0.56f)
            )
        }
        MaishaContext.POLITICS -> {
            // Classical dome silhouette
            drawCircle(
                color = tint.copy(alpha = 0.12f),
                radius = h * 0.48f,
                center = Offset(w * 0.82f, h * 0.85f)
            )
        }
        MaishaContext.FAME -> {
            // Crossed marquee spotlight cones
            scratch.primaryPath.apply {
                rewind()
                moveTo(w * 0.58f, 0f)
                lineTo(w * 0.72f, 0f)
                lineTo(w * 0.94f, h)
                lineTo(w * 0.66f, h)
                close()
            }
            drawPath(scratch.primaryPath, tint.copy(alpha = 0.14f))
        }
        MaishaContext.FAMILY -> {
            // Warm hearth glow arc
            drawCircle(
                color = tint.copy(alpha = 0.14f),
                radius = h * 0.62f,
                center = Offset(w * 0.84f, h * 0.95f)
            )
        }
        MaishaContext.RELOCATION -> {
            // Horizon meridian arcs
            drawCircle(
                color = tint.copy(alpha = 0.12f),
                radius = h * 0.85f,
                center = Offset(w * 0.88f, h * 1.1f),
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
                color = tint.copy(alpha = 0.09f),
                radius = h * 1.15f,
                center = Offset(w * 0.88f, h * 1.1f),
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
        MaishaContext.LEGACY -> {
            // Chiseled stone pediment corner ribs
            for (i in 0..3) {
                val inset = i * h * 0.16f
                drawCircle(
                    color = tint.copy(alpha = 0.10f),
                    radius = h * 0.72f - inset,
                    center = Offset(w * 0.85f, h * 0.52f),
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }
        }
    }
}

private fun DrawScope.drawContextMidLayer(
    context: MaishaContext,
    palette: MaishaContextPalette,
    scratch: ContextBannerDrawScratch
) {
    val w = size.width
    val h = size.height
    val tint = palette.secondaryAccent
    when (context) {
        MaishaContext.HEALTH -> {
            // Flowing stylized bio-rhythm bands (avoiding any red cross)
            scratch.primaryPath.apply {
                rewind()
                moveTo(w * 0.45f, h * 0.72f)
                cubicTo(w * 0.60f, h * 0.42f, w * 0.78f, h * 0.92f, w, h * 0.50f)
            }
            drawPath(
                path = scratch.primaryPath,
                color = tint.copy(alpha = 0.22f),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        MaishaContext.CAREER -> {
            // Stepped steel corporate towers
            val colW = w * 0.075f
            val bars = floatArrayOf(0.38f, 0.58f, 0.48f, 0.74f, 0.64f)
            bars.forEachIndexed { i, bf ->
                val x = w * 0.58f + i * (colW * 1.08f)
                val barH = h * bf
                drawRoundRect(
                    color = tint.copy(alpha = 0.18f),
                    topLeft = Offset(x, h - barH),
                    size = Size(colW * 0.82f, barH),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
            }
        }
        MaishaContext.FINANCE -> {
            // Stacked embossed coin cylinders on the right
            val stacks = intArrayOf(3, 5, 4, 6)
            val coinW = w * 0.075f
            val coinH = h * 0.10f
            stacks.forEachIndexed { sIdx, count ->
                val x = w * 0.62f + sIdx * (coinW * 1.16f)
                for (c in 0 until count) {
                    val y = h - (c + 1) * (coinH * 0.85f) - 4.dp.toPx()
                    drawRoundRect(
                        color = tint.copy(alpha = if (c == count - 1) 0.36f else 0.20f),
                        topLeft = Offset(x, y),
                        size = Size(coinW, coinH * 0.72f),
                        cornerRadius = CornerRadius(coinH * 0.36f)
                    )
                }
            }
        }
        MaishaContext.ROMANCE -> {
            // Soft layered hearts
            drawHeart(scratch.primaryPath, Offset(w * 0.80f, h * 0.46f), h * 0.34f, tint.copy(alpha = 0.20f))
            drawHeart(scratch.secondaryPath, Offset(w * 0.90f, h * 0.66f), h * 0.22f, tint.copy(alpha = 0.26f))
            drawHeart(scratch.accentPath, Offset(w * 0.68f, h * 0.68f), h * 0.16f, tint.copy(alpha = 0.16f))
        }
        MaishaContext.CRIME -> {
            // Forefront building contours + warm amber lighted windows
            val heights = floatArrayOf(0.55f, 0.80f, 0.62f)
            val bW = w * 0.11f
            heights.forEachIndexed { idx, hf ->
                val bx = w * 0.62f + idx * (bW * 1.15f)
                val by = h * (1f - hf)
                drawRect(
                    color = Color.Black.copy(alpha = 0.36f),
                    topLeft = Offset(bx, by),
                    size = Size(bW, h - by)
                )
                // Lit amber neon window dots
                for (r in 0..2) {
                    for (c in 0..1) {
                        if ((idx + r + c) % 2 == 0) {
                            drawRect(
                                color = tint.copy(alpha = 0.42f),
                                topLeft = Offset(
                                    bx + bW * (0.24f + c * 0.38f),
                                    by + h * (0.10f + r * 0.15f)
                                ),
                                size = Size(bW * 0.18f, h * 0.06f)
                            )
                        }
                    }
                }
            }
        }
        MaishaContext.PRISON -> {
            // Vertical iron bars and horizontal cross-lintel
            val barCount = 6
            val startX = w * 0.56f
            val spacing = (w * 0.42f) / barCount
            for (i in 0 until barCount) {
                val x = startX + i * spacing
                drawLine(
                    color = tint.copy(alpha = 0.28f),
                    start = Offset(x, 0f),
                    end = Offset(x, h),
                    strokeWidth = 3.dp.toPx()
                )
            }
            drawLine(
                color = tint.copy(alpha = 0.32f),
                start = Offset(w * 0.50f, h * 0.32f),
                end = Offset(w, h * 0.32f),
                strokeWidth = 4.dp.toPx()
            )
        }
        MaishaContext.EDUCATION -> {
            // Chalk mathematical parabola & triangle arc
            scratch.primaryPath.apply {
                rewind()
                moveTo(w * 0.54f, h * 0.80f)
                quadraticTo(w * 0.74f, h * 0.14f, w * 0.96f, h * 0.78f)
            }
            drawPath(
                path = scratch.primaryPath,
                color = tint.copy(alpha = 0.28f),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )
            drawCircle(
                color = tint.copy(alpha = 0.22f),
                radius = h * 0.24f,
                center = Offset(w * 0.86f, h * 0.46f),
                style = Stroke(width = 1.8.dp.toPx())
            )
        }
        MaishaContext.LEISURE -> {
            // Layered coastal horizon waves
            for (wave in 0..1) {
                val yBase = h * (0.64f + wave * 0.16f)
                scratch.primaryPath.apply {
                    rewind()
                    moveTo(w * 0.42f, yBase)
                    cubicTo(w * 0.62f, yBase - h * 0.14f, w * 0.82f, yBase + h * 0.12f, w, yBase - h * 0.04f)
                    lineTo(w, h)
                    lineTo(w * 0.42f, h)
                    close()
                }
                drawPath(scratch.primaryPath, tint.copy(alpha = 0.16f + wave * 0.08f))
            }
        }
        MaishaContext.POLITICS -> {
            // Civic colonnade pillars beneath pediment lintel
            val cols = 5
            val startX = w * 0.60f
            val colSpan = (w * 0.36f) / (cols - 1)
            for (i in 0 until cols) {
                val cx = startX + i * colSpan
                drawLine(
                    color = tint.copy(alpha = 0.30f),
                    start = Offset(cx, h * 0.30f),
                    end = Offset(cx, h),
                    strokeWidth = 4.dp.toPx()
                )
            }
            drawLine(
                color = tint.copy(alpha = 0.38f),
                start = Offset(w * 0.56f, h * 0.30f),
                end = Offset(w * 0.99f, h * 0.30f),
                strokeWidth = 3.5.dp.toPx()
            )
        }
        MaishaContext.BUSINESS -> {
            // Partial cog wheel + rising commerce bars
            val cogCenter = Offset(w * 0.86f, h * 0.56f)
            val cogR = h * 0.30f
            drawCircle(
                color = tint.copy(alpha = 0.24f),
                radius = cogR,
                center = cogCenter,
                style = Stroke(width = 4.dp.toPx())
            )
            for (t in 0 until 8) {
                val angle = (t * PI / 4.0).toFloat()
                drawLine(
                    color = tint.copy(alpha = 0.28f),
                    start = Offset(cogCenter.x + cos(angle) * (cogR - 2f), cogCenter.y + sin(angle) * (cogR - 2f)),
                    end = Offset(cogCenter.x + cos(angle) * (cogR + 6.dp.toPx()), cogCenter.y + sin(angle) * (cogR + 6.dp.toPx())),
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        MaishaContext.FAME -> {
            // Opposing marquee spotlight beam + 4-point starsparkles
            scratch.secondaryPath.apply {
                rewind()
                moveTo(w * 0.92f, 0f)
                lineTo(w * 0.80f, 0f)
                lineTo(w * 0.56f, h)
                lineTo(w * 0.82f, h)
                close()
            }
            drawPath(scratch.secondaryPath, tint.copy(alpha = 0.16f))
        }
        MaishaContext.FAMILY -> {
            // Botanical leaf spray curving upward
            val anchor = Offset(w * 0.86f, h * 0.88f)
            scratch.primaryPath.apply {
                rewind()
                moveTo(anchor.x, anchor.y)
                quadraticTo(w * 0.78f, h * 0.50f, w * 0.88f, h * 0.22f)
            }
            drawPath(
                scratch.primaryPath,
                tint.copy(alpha = 0.28f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
            drawCircle(tint.copy(alpha = 0.20f), h * 0.10f, Offset(w * 0.80f, h * 0.55f))
            drawCircle(tint.copy(alpha = 0.22f), h * 0.09f, Offset(w * 0.90f, h * 0.42f))
        }
        MaishaContext.RELOCATION -> {
            // Curved dotted travel arc between two waypoint pins
            scratch.primaryPath.apply {
                rewind()
                moveTo(w * 0.54f, h * 0.72f)
                cubicTo(w * 0.68f, h * 0.18f, w * 0.82f, h * 0.18f, w * 0.92f, h * 0.58f)
            }
            drawPath(
                path = scratch.primaryPath,
                color = tint.copy(alpha = 0.42f),
                style = Stroke(
                    width = 2.2.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = ROUTE_DASH_EFFECT
                )
            )
        }
        MaishaContext.LEGACY -> {
            // Heraldic shield silhouette & laurel arc
            val cx = w * 0.84f
            scratch.primaryPath.apply {
                rewind()
                moveTo(cx - h * 0.24f, h * 0.22f)
                lineTo(cx + h * 0.24f, h * 0.22f)
                lineTo(cx + h * 0.24f, h * 0.56f)
                quadraticTo(cx + h * 0.20f, h * 0.78f, cx, h * 0.88f)
                quadraticTo(cx - h * 0.20f, h * 0.78f, cx - h * 0.24f, h * 0.56f)
                close()
            }
            drawPath(
                scratch.primaryPath,
                tint.copy(alpha = 0.22f),
                style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
            )
        }
    }
}

private fun DrawScope.drawContextFrontLayer(
    context: MaishaContext,
    palette: MaishaContextPalette,
    scratch: ContextBannerDrawScratch,
    lowTier: Boolean
) {
    val w = size.width
    val h = size.height
    val tint = palette.secondaryAccent
    when (context) {
        MaishaContext.HEALTH -> {
            // Crisp ECG heartbeat trace across right half (zero red cross)
            val baseY = h * 0.52f
            scratch.accentPath.apply {
                rewind()
                moveTo(w * 0.48f, baseY)
                lineTo(w * 0.62f, baseY)
                lineTo(w * 0.66f, baseY - h * 0.14f)
                lineTo(w * 0.70f, baseY + h * 0.18f)
                lineTo(w * 0.74f, baseY - h * 0.30f)
                lineTo(w * 0.79f, baseY + h * 0.22f)
                lineTo(w * 0.83f, baseY)
                lineTo(w * 0.98f, baseY)
            }
            drawPath(
                path = scratch.accentPath,
                color = tint.copy(alpha = if (lowTier) 0.38f else 0.58f),
                style = Stroke(
                    width = 2.2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
        MaishaContext.FAME -> {
            drawSparkleStar(scratch.accentPath, Offset(w * 0.76f, h * 0.32f), h * 0.11f, tint.copy(alpha = 0.55f))
            drawSparkleStar(scratch.secondaryPath, Offset(w * 0.88f, h * 0.58f), h * 0.08f, tint.copy(alpha = 0.45f))
        }
        MaishaContext.RELOCATION -> {
            // Waypoint destination markers
            drawCircle(tint.copy(alpha = 0.60f), 4.dp.toPx(), Offset(w * 0.54f, h * 0.72f))
            drawCircle(tint.copy(alpha = 0.65f), 5.dp.toPx(), Offset(w * 0.92f, h * 0.58f))
            drawCircle(
                color = tint.copy(alpha = 0.32f),
                radius = 9.dp.toPx(),
                center = Offset(w * 0.92f, h * 0.58f),
                style = Stroke(width = 1.5.dp.toPx())
            )
        }
        MaishaContext.CRIME -> {
            // Amber neon roof edge stripe on foreground tower
            drawLine(
                color = palette.edgeGlow.copy(alpha = 0.62f),
                start = Offset(w * 0.68f, h * 0.20f),
                end = Offset(w * 0.84f, h * 0.20f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        MaishaContext.EDUCATION -> {
            // Crisp chalk underline highlight dot
            drawCircle(tint.copy(alpha = 0.52f), 3.5.dp.toPx(), Offset(w * 0.74f, h * 0.31f))
        }
        MaishaContext.BUSINESS -> {
            // Growth trajectory arrow highlight
            scratch.accentPath.apply {
                rewind()
                moveTo(w * 0.58f, h * 0.76f)
                lineTo(w * 0.70f, h * 0.56f)
                lineTo(w * 0.78f, h * 0.62f)
                lineTo(w * 0.92f, h * 0.30f)
            }
            drawPath(
                path = scratch.accentPath,
                color = tint.copy(alpha = 0.50f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        MaishaContext.CAREER -> {
            // Diagonal glass highlight sheen across towers
            drawLine(
                color = tint.copy(alpha = 0.28f),
                start = Offset(w * 0.70f, h * 0.90f),
                end = Offset(w * 0.94f, h * 0.22f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        else -> {
            // Subtle crisp specular orb matching foreground parallax layer
            drawCircle(
                color = tint.copy(alpha = 0.24f),
                radius = 4.dp.toPx(),
                center = Offset(w * 0.90f, h * 0.28f)
            )
        }
    }
}

private fun DrawScope.drawHeart(path: Path, center: Offset, radius: Float, color: Color) {
    path.apply {
        rewind()
        val topY = center.y - radius * 0.25f
        moveTo(center.x, center.y + radius * 0.75f)
        cubicTo(
            center.x - radius * 1.1f,
            center.y + radius * 0.1f,
            center.x - radius * 0.7f,
            topY - radius * 0.55f,
            center.x,
            topY + radius * 0.1f
        )
        cubicTo(
            center.x + radius * 0.7f,
            topY - radius * 0.55f,
            center.x + radius * 1.1f,
            center.y + radius * 0.1f,
            center.x,
            center.y + radius * 0.75f
        )
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawSparkleStar(path: Path, center: Offset, radius: Float, color: Color) {
    val inner = radius * 0.26f
    path.apply {
        rewind()
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}
