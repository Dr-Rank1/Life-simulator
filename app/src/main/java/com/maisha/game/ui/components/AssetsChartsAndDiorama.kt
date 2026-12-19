package com.maisha.game.ui.components

import android.graphics.Paint as AndroidPaint
import android.graphics.Typeface
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.TypicalCountryCurveCatalog
import com.maisha.game.data.model.AnnualCashFlow
import com.maisha.game.data.model.Asset
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CreditRatingTier
import com.maisha.game.data.model.YearSnapshot
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.MilestoneEngine
import com.maisha.game.domain.MilestonePin
import com.maisha.game.ui.summary.LifeSummaryFormatters
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.illustrations.AssetDetailLevel
import com.maisha.game.ui.illustrations.AssetIllustrationView
import com.maisha.game.ui.illustrations.resolveArchetypeForOwnedAsset
import com.maisha.game.ui.illustrations.resolvePaintVariantForOwnedAsset
import com.maisha.game.ui.kit.AgeLockChip
import com.maisha.game.ui.theme.AssetPaintPalettes
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SectionHeader
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.AssetCategoryIcon
import com.maisha.game.ui.theme.DioramaPalettes
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatCompactMoney
import com.maisha.game.util.formatMoney
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure Canvas line chart plotting lifetime net worth across [YearSnapshot] records with:
 * - 600ms draw-in reveal (static final frame on Low / ReduceMotion)
 * - Gradient area fill + soft glow stroke
 * - Interactive drag/tap age scrubber with haptic tick per year
 * - Optional "Typical life in your country" comparison curve
 * - Interactive [MilestoneEngine] pin cards & "View as table" accessibility toggle
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NetWorthHistoryChartCard(
    snapshots: List<YearSnapshot>,
    currentAge: Int,
    currentNetWorth: Int,
    currentCash: Int,
    countryCode: String,
    modifier: Modifier = Modifier,
    milestonePins: List<MilestonePin> = emptyList(),
    initialShowComparison: Boolean = false
) {
    val tokens = MaishaKitTheme.tokens
    val context = LocalContext.current
    val view = LocalView.current
    val reducedMotion = LocalReducedMotion.current
    val skipMotion = reducedMotion || LocalPerformanceTier.current == PerformanceTier.LOW

    val points = remember(snapshots, currentAge, currentNetWorth, currentCash) {
        if (snapshots.isNotEmpty()) {
            snapshots.sortedBy { it.age }
        } else {
            listOf(
                YearSnapshot(
                    age = currentAge,
                    netWorth = currentNetWorth,
                    cash = currentCash,
                    health = 0,
                    happiness = 0,
                    smarts = 0
                )
            )
        }
    }
    var showComparison by remember(countryCode) { mutableStateOf(initialShowComparison) }
    var showAsTable by remember { mutableStateOf(false) }
    var scrubIndex by remember(points.size) { mutableIntStateOf(-1) }
    var selectedPin by remember { mutableStateOf<MilestonePin?>(null) }

    val countryName = remember(countryCode) { countryDisplayName(countryCode) }
    val typicalSeries = remember(points, countryCode, showComparison) {
        if (showComparison) {
            TypicalCountryCurveCatalog.seriesForAges(countryCode, points.map { it.age }, context)
        } else {
            emptyList()
        }
    }

    val reveal = remember(points, skipMotion) { Animatable(if (skipMotion) 1f else 0f) }
    LaunchedEffect(points, skipMotion) {
        if (skipMotion) {
            reveal.snapTo(1f)
        } else {
            reveal.snapTo(0f)
            reveal.animateTo(1f, tween(durationMillis = 600, easing = FastOutSlowInEasing))
        }
    }

    val peakNetWorth = remember(points) { points.maxOf { it.netWorth } }
    val minRaw = remember(points) { points.minOf { it.netWorth } }
    val maxRaw = remember(points) { points.maxOf { it.netWorth } }
    val visiblePins = remember(milestonePins, points) {
        val lo = points.first().age
        val hi = points.last().age
        milestonePins.filter { it.age in lo..hi }.take(6)
    }
    val chartCd = buildNetWorthTrendSummary(points, countryCode)
    val positiveColor = tokens.positive.accent
    val dangerColor = tokens.danger.accent
    val typicalColor = tokens.info.accent
    val pinColor = tokens.warm.accent
    val gridColor = tokens.hairline
    val surfaceBg = tokens.surface

    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = LedgeCardVariant.RAISED,
        tone = Tone.NEUTRAL
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionHeader(
                title = stringResource(R.string.wealth_chart_net_worth_title),
                icon = AppIcons.MarketsChart,
                tone = Tone.BRAND
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    label = if (points.size <= 1) {
                        stringResource(R.string.wealth_chart_one_year_fmt, points.first().age)
                    } else {
                        stringResource(R.string.wealth_chart_years_span_fmt, points.size)
                    },
                    tone = Tone.INFO
                )
                StatusPill(
                    label = stringResource(
                        R.string.wealth_chart_peak_fmt,
                        formatCompactMoney(peakNetWorth, countryCode)
                    ),
                    tone = if (peakNetWorth >= 0) Tone.POSITIVE else Tone.DANGER
                )
                FilterChip(
                    selected = showComparison,
                    onClick = { showComparison = !showComparison },
                    label = { Text(stringResource(R.string.chart_typical_country_toggle, countryName)) },
                    modifier = Modifier.testTag("chart_compare_typical_toggle")
                )
                FilterChip(
                    selected = showAsTable,
                    onClick = { showAsTable = !showAsTable },
                    label = {
                        Text(
                            stringResource(
                                if (showAsTable) R.string.chart_view_as_chart else R.string.chart_view_as_table
                            )
                        )
                    },
                    modifier = Modifier.testTag("chart_table_toggle_net_worth")
                )
            }

            if (snapshots.isEmpty()) {
                Text(
                    text = stringResource(R.string.wealth_chart_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
            }

            if (showAsTable) {
                ChartDataTable(
                    headers = listOf(
                        stringResource(R.string.chart_table_col_age),
                        stringResource(R.string.chart_table_col_net_worth),
                        stringResource(R.string.chart_table_col_typical)
                    ),
                    rows = points.mapIndexed { idx, snap ->
                        listOf(
                            "${snap.age}",
                            formatCompactMoney(snap.netWorth, countryCode),
                            typicalSeries.getOrNull(idx)?.let { formatCompactMoney(it, countryCode) }
                                ?: formatCompactMoney(TypicalCountryCurveCatalog.interpolateTypicalNetWorth(countryCode, snap.age, context), countryCode)
                        )
                    }.takeLast(12),
                    modifier = Modifier.testTag("chart_table_net_worth")
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(
                            R.string.wealth_chart_high_fmt,
                            formatCompactMoney(maxRaw, countryCode)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkSecondary
                    )
                    val activeScrub = points.getOrNull(scrubIndex)
                    Text(
                        text = if (activeScrub != null) {
                            stringResource(
                                R.string.chart_scrub_age_value_fmt,
                                activeScrub.age,
                                formatCompactMoney(activeScrub.netWorth, countryCode)
                            )
                        } else {
                            stringResource(
                                R.string.wealth_chart_low_fmt,
                                formatCompactMoney(minRaw, countryCode)
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (activeScrub != null) FontWeight.Bold else FontWeight.Normal,
                        color = if (activeScrub != null) tokens.brand.accent else tokens.inkTertiary,
                        modifier = Modifier.testTag("net_worth_scrub_readout")
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.surfaceSunken)
                        .semantics { contentDescription = chartCd }
                        .pointerInput(points) {
                            fun pickIndexForX(x: Float) {
                                if (points.isEmpty()) return
                                val padH = 12.dp.toPx()
                                val plotW = (size.width - padH * 2f).coerceAtLeast(1f)
                                val frac = ((x - padH) / plotW).coerceIn(0f, 1f)
                                val target = (frac * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                                if (target != scrubIndex) {
                                    scrubIndex = target
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                            }
                            detectTapGestures { offset -> pickIndexForX(offset.x) }
                        }
                        .pointerInput(points) {
                            fun pickIndexForX(x: Float) {
                                if (points.isEmpty()) return
                                val padH = 12.dp.toPx()
                                val plotW = (size.width - padH * 2f).coerceAtLeast(1f)
                                val frac = ((x - padH) / plotW).coerceIn(0f, 1f)
                                val target = (frac * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                                if (target != scrubIndex) {
                                    scrubIndex = target
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                            }
                            detectHorizontalDragGestures(
                                onDragStart = { offset -> pickIndexForX(offset.x) },
                                onHorizontalDrag = { change, _ -> pickIndexForX(change.position.x) }
                            )
                        }
                        .drawWithCache {
                            val padH = 12.dp.toPx()
                            val padV = 14.dp.toPx()
                            val plotW = (size.width - padH * 2f).coerceAtLeast(1f)
                            val plotH = (size.height - padV * 2f).coerceAtLeast(1f)

                            val combinedMin = min(minRaw, typicalSeries.minOrNull() ?: minRaw)
                            val combinedMax = max(maxRaw, typicalSeries.maxOrNull() ?: maxRaw)
                            val domainMin = min(0f, combinedMin.toFloat())
                            val domainMax = max(0f, combinedMax.toFloat())
                            val span = (domainMax - domainMin).let { diff ->
                                if (diff < 1f) 2_000f else diff
                            }
                            val lowBound = if (domainMax == domainMin) domainMin - 1_000f else domainMin

                            fun yFor(value: Int): Float {
                                val norm = ((value.toFloat() - lowBound) / span).coerceIn(0f, 1f)
                                return padV + plotH * (1f - norm)
                            }

                            val zeroY = yFor(0)
                            val latestPositive = points.last().netWorth >= 0
                            val primaryColor = if (latestPositive) positiveColor else dangerColor
                            val glowStroke = Stroke(
                                width = 6.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                            val lineStroke = Stroke(
                                width = 2.6.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                            val typicalStroke = Stroke(
                                width = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            )
                            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                            val dotOuterRadius = 6.dp.toPx()
                            val dotInnerRadius = 3.2.dp.toPx()

                            val coords = if (points.size == 1) {
                                listOf(Offset(padH + plotW * 0.5f, yFor(points.first().netWorth)))
                            } else {
                                val denom = (points.size - 1).toFloat()
                                points.mapIndexed { idx, snap ->
                                    Offset(
                                        x = padH + (idx / denom) * plotW,
                                        y = yFor(snap.netWorth)
                                    )
                                }
                            }
                            val typicalCoords = if (typicalSeries.size == points.size && points.size >= 2) {
                                val denom = (points.size - 1).toFloat()
                                typicalSeries.mapIndexed { idx, value ->
                                    Offset(x = padH + (idx / denom) * plotW, y = yFor(value))
                                }
                            } else {
                                emptyList()
                            }

                            val linePath = Path()
                            val fillPath = Path()
                            if (coords.size >= 2) {
                                linePath.moveTo(coords.first().x, coords.first().y)
                                fillPath.moveTo(coords.first().x, zeroY)
                                fillPath.lineTo(coords.first().x, coords.first().y)
                                for (i in 1 until coords.size) {
                                    linePath.lineTo(coords[i].x, coords[i].y)
                                    fillPath.lineTo(coords[i].x, coords[i].y)
                                }
                                fillPath.lineTo(coords.last().x, zeroY)
                                fillPath.close()
                            }
                            val typicalPath = Path()
                            if (typicalCoords.size >= 2) {
                                typicalPath.moveTo(typicalCoords.first().x, typicalCoords.first().y)
                                for (i in 1 until typicalCoords.size) {
                                    typicalPath.lineTo(typicalCoords[i].x, typicalCoords[i].y)
                                }
                            }

                            val areaBrush = Brush.verticalGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = 0.28f),
                                    primaryColor.copy(alpha = 0.02f)
                                ),
                                startY = padV,
                                endY = size.height
                            )
                            val peakIdx = points.indices.maxByOrNull { points[it].netWorth } ?: 0
                            val highlightPoints = when {
                                coords.size == 1 -> listOf(coords.first())
                                coords.size <= 12 -> coords
                                else -> listOf(coords.first(), coords[peakIdx], coords.last()).distinct()
                            }
                            val pinXPositions = visiblePins.map { pin ->
                                val idx = points.indexOfFirst { it.age >= pin.age }.takeIf { it >= 0 } ?: points.lastIndex
                                coords.getOrNull(idx)?.x ?: (padH + plotW * 0.5f)
                            }

                            onDrawBehind {
                                for (step in 1..3) {
                                    val gy = padV + (plotH * step / 4f)
                                    drawLine(
                                        color = gridColor.copy(alpha = 0.45f),
                                        start = Offset(padH, gy),
                                        end = Offset(size.width - padH, gy),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                }
                                drawLine(
                                    color = gridColor,
                                    start = Offset(padH, zeroY),
                                    end = Offset(size.width - padH, zeroY),
                                    strokeWidth = 1.2.dp.toPx(),
                                    pathEffect = dashEffect
                                )

                                val clipRight = padH + plotW * reveal.value.coerceIn(0f, 1f) + 8f
                                clipRect(left = 0f, top = 0f, right = clipRight, bottom = size.height) {
                                    if (typicalCoords.size >= 2) {
                                        drawPath(path = typicalPath, color = typicalColor.copy(alpha = 0.72f), style = typicalStroke)
                                    }
                                    if (coords.size == 1) {
                                        val c = coords.first()
                                        drawLine(
                                            color = primaryColor.copy(alpha = 0.55f),
                                            start = Offset(padH, c.y),
                                            end = Offset(size.width - padH, c.y),
                                            strokeWidth = 2.dp.toPx(),
                                            pathEffect = dashEffect
                                        )
                                        drawCircle(color = primaryColor.copy(alpha = 0.25f), radius = dotOuterRadius * 1.6f, center = c)
                                        drawCircle(color = surfaceBg, radius = dotOuterRadius, center = c)
                                        drawCircle(color = primaryColor, radius = dotInnerRadius, center = c)
                                    } else {
                                        drawPath(path = fillPath, brush = areaBrush)
                                        drawPath(path = linePath, color = primaryColor.copy(alpha = 0.22f), style = glowStroke)
                                        drawPath(path = linePath, color = primaryColor, style = lineStroke)
                                        highlightPoints.forEach { pt ->
                                            drawCircle(color = surfaceBg, radius = dotOuterRadius * 0.85f, center = pt)
                                            drawCircle(color = primaryColor, radius = dotInnerRadius * 0.9f, center = pt)
                                        }
                                        val last = coords.last()
                                        drawCircle(color = primaryColor.copy(alpha = 0.22f), radius = dotOuterRadius * 1.45f, center = last)
                                        drawCircle(color = surfaceBg, radius = dotOuterRadius, center = last)
                                        drawCircle(color = primaryColor, radius = dotInnerRadius, center = last)
                                    }

                                    pinXPositions.forEach { px ->
                                        drawLine(
                                            color = pinColor.copy(alpha = 0.45f),
                                            start = Offset(px, padV),
                                            end = Offset(px, padV + plotH),
                                            strokeWidth = 1.dp.toPx(),
                                            pathEffect = dashEffect
                                        )
                                        drawCircle(color = pinColor, radius = 4.dp.toPx(), center = Offset(px, padV))
                                    }
                                }

                                val activePt = coords.getOrNull(scrubIndex)
                                if (activePt != null) {
                                    drawLine(
                                        color = primaryColor.copy(alpha = 0.72f),
                                        start = Offset(activePt.x, padV),
                                        end = Offset(activePt.x, padV + plotH),
                                        strokeWidth = 1.6.dp.toPx()
                                    )
                                    drawCircle(color = surfaceBg, radius = dotOuterRadius * 1.2f, center = activePt)
                                    drawCircle(color = primaryColor, radius = dotInnerRadius * 1.2f, center = activePt)
                                }
                            }
                        }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (points.size == 1) {
                        Spacer(modifier = Modifier.width(1.dp))
                        Text(
                            text = stringResource(R.string.format_age, points.first().age),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.inkSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(1.dp))
                    } else {
                        Text(
                            text = stringResource(R.string.format_age, points.first().age),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.inkTertiary
                        )
                        if (points.size >= 6) {
                            val mid = points[points.size / 2]
                            Text(
                                text = stringResource(R.string.format_age, mid.age),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.inkTertiary
                            )
                        }
                        Text(
                            text = stringResource(R.string.format_age, points.last().age),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.inkSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (visiblePins.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        visiblePins.forEach { pin ->
                            val title = LifeSummaryFormatters.milestoneLabel(pin.milestoneId)
                            TagChip(
                                label = stringResource(R.string.chart_milestone_pin_card_fmt, pin.age, title),
                                tone = Tone.WARM,
                                selected = selectedPin == pin,
                                onClick = { selectedPin = if (selectedPin == pin) null else pin }
                            )
                        }
                    }
                    selectedPin?.let { pin ->
                        LedgeCard(
                            variant = LedgeCardVariant.TINTED,
                            tone = Tone.WARM,
                            hasLedge = false,
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("milestone_pin_card")
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.chart_milestone_pin_card_fmt,
                                    pin.age,
                                    LifeSummaryFormatters.milestoneLabel(pin.milestoneId)
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = tokens.warm.onContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class AllocationSlice(
    val labelRes: Int,
    val amount: Int,
    val color: Color
)

/**
 * Pure Canvas wealth allocation donut with rounded caps, gaps, animated center numeral,
 * distinct non-color pattern signatures per segment, and View-as-table toggle.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AllocationDonutCard(
    character: Character,
    netWorth: Int,
    countryCode: String,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val skipMotion = LocalReducedMotion.current || LocalPerformanceTier.current == PerformanceTier.LOW
    var showAsTable by remember { mutableStateOf(false) }

    val animatedNetWorth by animateIntAsState(
        targetValue = netWorth,
        animationSpec = if (skipMotion) snap() else tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "donutCenterValue"
    )

    val slices = remember(character, tokens) {
        val cash = character.stats.money.coerceAtLeast(0)
        val savings = (character.savingsBalance +
            character.finance.juniorTrustBalance +
            character.finance.countryInstrumentBalance).coerceAtLeast(0)
        val portfolio = character.investmentPortfolioValue.coerceAtLeast(0)
        val property = character.assets
            .filter { it.type == AssetType.HOUSE || it.type == AssetType.LAND }
            .sumOf { it.currentValue.coerceAtLeast(0) }
        val vehicles = character.assets.filter {
            it.type == AssetType.CAR || it.type == AssetType.MOTORBIKE ||
                it.type == AssetType.BOAT || it.type == AssetType.PRIVATE_JET
        }.sumOf { it.currentValue.coerceAtLeast(0) }
        val debt = (character.assets.sumOf { it.mortgageBalance.coerceAtLeast(0) } +
            character.education.studentLoanBalance.coerceAtLeast(0) +
            character.finance.creditLineBalance.coerceAtLeast(0) +
            character.finance.mobileOverdraftUsed.coerceAtLeast(0))

        listOf(
            AllocationSlice(R.string.wealth_alloc_cash, cash, tokens.positive.accent),
            AllocationSlice(R.string.wealth_alloc_savings, savings, tokens.info.accent),
            AllocationSlice(R.string.wealth_alloc_portfolio, portfolio, tokens.brand.accent),
            AllocationSlice(R.string.wealth_alloc_property, property, tokens.warm.accent),
            AllocationSlice(R.string.wealth_alloc_vehicles, vehicles, tokens.sunriseStart),
            AllocationSlice(R.string.wealth_alloc_debt, debt, tokens.danger.accent)
        )
    }

    val totalVolume = remember(slices) { slices.sumOf { it.amount.toLong() }.coerceAtLeast(0L) }
    val nonZeroSlices = remember(slices) { slices.mapIndexedNotNull { idx, s -> if (s.amount > 0) idx to s else null } }
    val totalDebt = slices.last().amount
    val grossHoldings = (totalVolume - totalDebt).coerceAtLeast(0L).toInt()
    val cd = stringResource(R.string.wealth_donut_cd_fmt, nonZeroSlices.size)
    val trackColor = tokens.surfaceSunken
    val patternStrokeColor = Color.White.copy(alpha = 0.45f)

    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = LedgeCardVariant.RAISED,
        tone = Tone.NEUTRAL
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    SectionHeader(
                        title = stringResource(R.string.wealth_donut_title),
                        icon = AppIcons.Wealth,
                        tone = Tone.INFO
                    )
                }
                FilterChip(
                    selected = showAsTable,
                    onClick = { showAsTable = !showAsTable },
                    label = {
                        Text(
                            stringResource(
                                if (showAsTable) R.string.chart_view_as_chart else R.string.chart_view_as_table
                            )
                        )
                    },
                    modifier = Modifier.testTag("chart_table_toggle_donut")
                )
            }

            if (totalVolume == 0L) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(116.dp)
                            .semantics { contentDescription = cd }
                    ) {
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = formatCompactMoney(animatedNetWorth, countryCode),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkSecondary
                    )
                }
                Text(
                    text = stringResource(R.string.wealth_donut_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
            } else if (showAsTable) {
                val labels = slices.map { stringResource(it.labelRes) }
                ChartDataTable(
                    headers = listOf(
                        stringResource(R.string.chart_table_col_category),
                        stringResource(R.string.chart_table_col_amount),
                        stringResource(R.string.chart_table_col_share)
                    ),
                    rows = slices.mapIndexed { idx, slice ->
                        val pct = ((slice.amount.toDouble() / totalVolume.toDouble()) * 100.0).roundToInt()
                        listOf(
                            labels[idx],
                            formatCompactMoney(slice.amount, countryCode),
                            "$pct%"
                        )
                    },
                    modifier = Modifier.testTag("chart_table_donut")
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(152.dp)
                            .semantics { contentDescription = cd }
                            .drawWithCache {
                                val ringWidth = 17.dp.toPx()
                                val inset = ringWidth / 2f
                                val arcSize = Size(size.width - ringWidth, size.height - ringWidth)
                                val topLeft = Offset(inset, inset)
                                val stroke = Stroke(width = ringWidth, cap = StrokeCap.Round)
                                val gapDeg = if (nonZeroSlices.size > 1) 7.5f else 0f
                                val rawAngles = nonZeroSlices.map { (_, slice) ->
                                    (slice.amount.toFloat() / totalVolume.toFloat()) * 360f
                                }
                                val sliceDotRadii = 1.6.dp.toPx()

                                onDrawBehind {
                                    drawArc(
                                        color = trackColor,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = stroke
                                    )
                                    var cursor = -90f
                                    nonZeroSlices.forEachIndexed { pos, (origIdx, slice) ->
                                        val sweep = (rawAngles[pos] - gapDeg).coerceAtLeast(3f)
                                        val startDeg = cursor + gapDeg * 0.5f
                                        drawArc(
                                            color = slice.color,
                                            startAngle = startDeg,
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            topLeft = topLeft,
                                            size = arcSize,
                                            style = stroke
                                        )
                                        // Non-color pattern marker ticks around arc centerline
                                        val stepDeg = if (origIdx % 2 == 0) 9.0f else 14.0f
                                        val rMid = (size.minDimension - ringWidth) * 0.5f
                                        var d = 3f
                                        while (d < sweep - 3f) {
                                            val rad = Math.toRadians((startDeg + d).toDouble())
                                            val mx = center.x + (rMid * kotlin.math.cos(rad)).toFloat()
                                            val my = center.y + (rMid * kotlin.math.sin(rad)).toFloat()
                                            when (origIdx % 3) {
                                                0 -> drawCircle(patternStrokeColor, sliceDotRadii, Offset(mx, my))
                                                1 -> drawLine(
                                                    patternStrokeColor,
                                                    Offset(mx - 2.5f, my - 2.5f),
                                                    Offset(mx + 2.5f, my + 2.5f),
                                                    1.6.dp.toPx(),
                                                    StrokeCap.Round
                                                )
                                                else -> drawLine(
                                                    patternStrokeColor,
                                                    Offset(mx - 3f, my),
                                                    Offset(mx + 3f, my),
                                                    1.6.dp.toPx(),
                                                    StrokeCap.Round
                                                )
                                            }
                                            d += stepDeg
                                        }
                                        cursor += rawAngles[pos]
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        ) {
                            Text(
                                text = formatCompactMoney(animatedNetWorth, countryCode),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = tokens.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.finance_net_worth),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.inkTertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 2-column readable breakdown grid with color + pattern glyph
                slices.chunked(2).forEachIndexed { rowIdx, pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEachIndexed { colIdx, slice ->
                            val origIdx = rowIdx * 2 + colIdx
                            val pct = ((slice.amount.toDouble() / totalVolume.toDouble()) * 100.0).roundToInt()
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tokens.surfaceSunken)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Canvas(modifier = Modifier.size(12.dp).clip(CircleShape)) {
                                    drawCircle(slice.color)
                                    when (origIdx % 3) {
                                        0 -> drawCircle(Color.White.copy(alpha = 0.72f), size.minDimension * 0.16f)
                                        1 -> drawLine(Color.White.copy(alpha = 0.78f), Offset(2f, 2f), Offset(size.width - 2f, size.height - 2f), 1.6f)
                                        else -> drawLine(Color.White.copy(alpha = 0.78f), Offset(2f, center.y), Offset(size.width - 2f, center.y), 1.6f)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(slice.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${formatCompactMoney(slice.amount, countryCode)} ($pct%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        label = stringResource(
                            R.string.wealth_donut_gross_assets_fmt,
                            formatCompactMoney(grossHoldings, countryCode)
                        ),
                        tone = Tone.INFO
                    )
                    if (totalDebt > 0) {
                        StatusPill(
                            label = stringResource(
                                R.string.wealth_donut_debt_note_fmt,
                                formatMoney(totalDebt, countryCode)
                            ),
                            tone = Tone.DANGER
                        )
                    }
                }
            }
        }
    }
}

private data class WaterfallStep(
    val labelRes: Int,
    val startYVal: Int,
    val endYVal: Int,
    val displayDelta: Int,
    val color: Color
)

/**
 * Pure Canvas annual cash-flow waterfall showing Income -> Tax -> Living -> Upkeep -> Debt -> Net
 * with connector bridges, floating delta labels, tonal gradients, and View-as-table toggle.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CashFlowWaterfallCard(
    cashFlow: AnnualCashFlow,
    countryCode: String,
    onOpenFullLedger: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    var showAsTable by remember { mutableStateOf(false) }

    val steps = remember(cashFlow, tokens) {
        val upkeep = cashFlow.assetUpkeep + cashFlow.petUpkeep + cashFlow.childSupport + cashFlow.otherExpenses
        val debt = cashFlow.mortgagePayments + cashFlow.studentLoanPayment + cashFlow.creditLinePayment
        val afterIncome = cashFlow.grossIncome
        val afterTax = afterIncome - cashFlow.incomeTax
        val afterLiving = afterTax - cashFlow.livingCost
        val afterUpkeep = afterLiving - upkeep
        val net = afterUpkeep - debt

        listOf(
            WaterfallStep(R.string.wealth_waterfall_income, 0, afterIncome, cashFlow.grossIncome, tokens.positive.accent),
            WaterfallStep(R.string.wealth_waterfall_tax, afterIncome, afterTax, -cashFlow.incomeTax, tokens.warning.accent),
            WaterfallStep(R.string.wealth_waterfall_living, afterTax, afterLiving, -cashFlow.livingCost, tokens.brand.accent),
            WaterfallStep(R.string.wealth_waterfall_upkeep, afterLiving, afterUpkeep, -upkeep, tokens.info.accent),
            WaterfallStep(R.string.wealth_waterfall_debt, afterUpkeep, net, -debt, tokens.danger.accent),
            WaterfallStep(
                R.string.wealth_waterfall_net,
                0,
                net,
                cashFlow.netCashFlow,
                if (cashFlow.netCashFlow >= 0) tokens.positive.accent else tokens.danger.accent
            )
        )
    }

    val cd = stringResource(
        R.string.wealth_waterfall_cd_fmt,
        formatMoney(cashFlow.grossIncome, countryCode),
        formatMoney(cashFlow.netCashFlow, countryCode)
    )
    val hairline = tokens.hairline
    val labelInkArgb = tokens.inkPrimary.toArgb()

    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = LedgeCardVariant.RAISED,
        tone = Tone.NEUTRAL
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionHeader(
                title = stringResource(R.string.wealth_waterfall_title),
                icon = AppIcons.MarketsChart,
                tone = Tone.POSITIVE,
                actionLabel = stringResource(R.string.wealth_waterfall_tap_ledger),
                onActionClick = onOpenFullLedger
            )

            FilterChip(
                selected = showAsTable,
                onClick = { showAsTable = !showAsTable },
                label = {
                    Text(
                        stringResource(
                            if (showAsTable) R.string.chart_view_as_chart else R.string.chart_view_as_table
                        )
                    )
                },
                modifier = Modifier.testTag("chart_table_toggle_waterfall")
            )

            if (showAsTable) {
                val labels = steps.map { stringResource(it.labelRes) }
                ChartDataTable(
                    headers = listOf(
                        stringResource(R.string.chart_table_col_category),
                        stringResource(R.string.chart_table_col_change),
                        stringResource(R.string.chart_table_col_running)
                    ),
                    rows = steps.mapIndexed { idx, step ->
                        listOf(
                            labels[idx],
                            formatCompactMoney(step.displayDelta, countryCode),
                            formatCompactMoney(step.endYVal, countryCode)
                        )
                    },
                    modifier = Modifier.testTag("chart_table_waterfall")
                )
            } else {
                val stepCompactLabels = remember(steps, countryCode) {
                    steps.map { formatCompactMoney(it.displayDelta, countryCode) }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.surfaceSunken)
                        .semantics { contentDescription = cd }
                        .drawWithCache {
                            val padH = 10.dp.toPx()
                            val padTop = 22.dp.toPx()
                            val padBottom = 18.dp.toPx()
                            val plotW = (size.width - padH * 2f).coerceAtLeast(1f)
                            val plotH = (size.height - padTop - padBottom).coerceAtLeast(1f)

                            val allValues = steps.flatMap { listOf(it.startYVal, it.endYVal, 0) }
                            val rawMin = allValues.minOrNull() ?: 0
                            val rawMax = allValues.maxOrNull() ?: 0
                            val span = (rawMax - rawMin).toFloat().let { if (it < 1f) 10_000f else it }
                            val low = if (rawMax == rawMin) -5_000f else rawMin.toFloat()

                            fun yPos(v: Int): Float {
                                val norm = ((v.toFloat() - low) / span).coerceIn(0f, 1f)
                                return padTop + plotH * (1f - norm)
                            }

                            val zeroY = yPos(0)
                            val count = steps.size
                            val slotW = plotW / count
                            val barW = (slotW * 0.54f).coerceAtLeast(8.dp.toPx())
                            val barOffsetX = (slotW - barW) / 2f
                            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
                            val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            val minBarH = 4.dp.toPx()
                            val textPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                                color = labelInkArgb
                                textSize = 9.sp.toPx()
                                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                                textAlign = AndroidPaint.Align.CENTER
                            }

                            onDrawBehind {
                                drawLine(
                                    color = hairline,
                                    start = Offset(padH, zeroY),
                                    end = Offset(size.width - padH, zeroY),
                                    strokeWidth = 1.2.dp.toPx()
                                )

                                steps.forEachIndexed { idx, step ->
                                    val xLeft = padH + idx * slotW + barOffsetX
                                    val y1 = yPos(step.startYVal)
                                    val y2 = yPos(step.endYVal)
                                    val top = min(y1, y2)
                                    val rawHeight = kotlin.math.abs(y2 - y1)
                                    val drawH = if (step.displayDelta == 0) 2.dp.toPx() else max(minBarH, rawHeight)

                                    drawRoundRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(step.color, step.color.copy(alpha = 0.72f)),
                                            startY = top,
                                            endY = top + drawH
                                        ),
                                        topLeft = Offset(xLeft, top),
                                        size = Size(barW, drawH),
                                        cornerRadius = corner
                                    )

                                    // Floating value label anchored cleanly above/below bar
                                    val floatY = if (step.displayDelta >= 0) {
                                        (top - 5.dp.toPx()).coerceAtLeast(11.dp.toPx())
                                    } else {
                                        (top + drawH + 11.dp.toPx()).coerceAtMost(size.height - 4.dp.toPx())
                                    }
                                    drawContext.canvas.nativeCanvas.drawText(
                                        stepCompactLabels[idx],
                                        xLeft + barW * 0.5f,
                                        floatY,
                                        textPaint
                                    )

                                    if (idx < steps.lastIndex) {
                                        val nextLeft = padH + (idx + 1) * slotW + barOffsetX
                                        val bridgeY = if (idx == steps.lastIndex - 1) y2 else y2
                                        drawLine(
                                            color = hairline,
                                            start = Offset(xLeft + barW, bridgeY),
                                            end = Offset(nextLeft, bridgeY),
                                            strokeWidth = 1.dp.toPx(),
                                            pathEffect = dash
                                        )
                                    }
                                }
                            }
                        }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    steps.forEach { step ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(step.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = formatCompactMoney(step.displayDelta, countryCode),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = step.color,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChartDataTable(
    headers: List<String>,
    rows: List<List<String>>,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.surfaceSunken)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            headers.forEach { heading ->
                Text(
                    text = heading,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEach { cell ->
                    Text(
                        text = cell,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun buildNetWorthTrendSummary(points: List<YearSnapshot>, countryCode: String): String {
    if (points.size <= 1) {
        val p = points.first()
        return stringResource(
            R.string.chart_trend_steady_fmt,
            formatMoney(p.netWorth, countryCode),
            p.age
        )
    }
    val first = points.first()
    val last = points.last()
    return when {
        last.netWorth > first.netWorth -> stringResource(
            R.string.chart_trend_rose_fmt,
            formatMoney(first.netWorth, countryCode),
            first.age,
            formatMoney(last.netWorth, countryCode),
            last.age
        )
        last.netWorth < first.netWorth -> stringResource(
            R.string.chart_trend_fell_fmt,
            formatMoney(first.netWorth, countryCode),
            first.age,
            formatMoney(last.netWorth, countryCode),
            last.age
        )
        else -> stringResource(
            R.string.chart_trend_steady_fmt,
            formatMoney(last.netWorth, countryCode),
            last.age
        )
    }
}

/**
 * Semicircular 300..850 credit score gauge with rating tier labels and actionable drivers.
 */
@Composable
fun CreditScoreGaugeCard(
    character: Character,
    financeEngine: FinanceEngine,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val score = character.finance.creditScore.coerceIn(300, 850)
    val tier = CreditRatingTier.forScore(score)
    val tierLabel = when (tier) {
        CreditRatingTier.EXCELLENT -> stringResource(R.string.credit_tier_excellent)
        CreditRatingTier.GOOD -> stringResource(R.string.credit_tier_good)
        CreditRatingTier.FAIR -> stringResource(R.string.credit_tier_fair)
        CreditRatingTier.POOR -> stringResource(R.string.credit_tier_poor)
    }
    val tierTone = when (tier) {
        CreditRatingTier.EXCELLENT -> Tone.POSITIVE
        CreditRatingTier.GOOD -> Tone.INFO
        CreditRatingTier.FAIR -> Tone.WARNING
        CreditRatingTier.POOR -> Tone.DANGER
    }
    val gaugeCd = stringResource(R.string.credit_gauge_cd_fmt, score, tierLabel)
    val creditLimit = financeEngine.calculateCreditLimit(character)
    val utilFraction = if (creditLimit > 0) {
        character.finance.creditLineBalance.toFloat() / creditLimit.toFloat()
    } else 0f

    val poorColor = tokens.danger.accent
    val fairColor = tokens.warning.accent
    val goodColor = tokens.info.accent
    val excColor = tokens.positive.accent
    val indicatorColor = tokens.resolve(tierTone).accent
    val ringSurface = tokens.surface

    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = LedgeCardVariant.RAISED,
        tone = Tone.NEUTRAL
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionHeader(
                title = stringResource(R.string.credit_score_title),
                icon = AppIcons.CreditCard,
                tone = tierTone
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .semantics { contentDescription = gaugeCd }
                    .drawWithCache {
                        val strokeW = 14.dp.toPx()
                        val dia = min(size.width * 0.72f, (size.height - strokeW) * 1.65f)
                        val left = (size.width - dia) / 2f
                        val top = 12.dp.toPx()
                        val arcSize = Size(dia, dia)
                        val stroke = Stroke(width = strokeW, cap = StrokeCap.Round)
                        val startAngle = 165f
                        val totalSweep = 210f
                        val normScore = ((score - 300) / 550f).coerceIn(0f, 1f)
                        val markerRad = ((startAngle + totalSweep * normScore) * PI / 180.0)
                        val cx = left + dia / 2f
                        val cy = top + dia / 2f
                        val radius = dia / 2f
                        val thumb = Offset(
                            x = cx + (radius * cos(markerRad)).toFloat(),
                            y = cy + (radius * sin(markerRad)).toFloat()
                        )
                        val segmentGap = 4f
                        val s1 = ((580 - 300) / 550f) * totalSweep - segmentGap
                        val s2 = ((670 - 580) / 550f) * totalSweep - segmentGap
                        val s3 = ((750 - 670) / 550f) * totalSweep - segmentGap
                        val s4 = ((850 - 750) / 550f) * totalSweep
                        val a1 = startAngle
                        val a2 = startAngle + ((580 - 300) / 550f) * totalSweep
                        val a3 = startAngle + ((670 - 300) / 550f) * totalSweep
                        val a4 = startAngle + ((750 - 300) / 550f) * totalSweep
                        val outerDot = 9.dp.toPx()
                        val innerDot = 5.dp.toPx()

                        onDrawBehind {
                            drawArc(poorColor.copy(alpha = 0.25f), a1, s1, false, Offset(left, top), arcSize, style = stroke)
                            drawArc(fairColor.copy(alpha = 0.25f), a2, s2, false, Offset(left, top), arcSize, style = stroke)
                            drawArc(goodColor.copy(alpha = 0.25f), a3, s3, false, Offset(left, top), arcSize, style = stroke)
                            drawArc(excColor.copy(alpha = 0.25f), a4, s4, false, Offset(left, top), arcSize, style = stroke)

                            drawArc(
                                color = indicatorColor,
                                startAngle = startAngle,
                                sweepAngle = (totalSweep * normScore).coerceAtLeast(3f),
                                useCenter = false,
                                topLeft = Offset(left, top),
                                size = arcSize,
                                style = stroke
                            )
                            drawCircle(color = ringSurface, radius = outerDot, center = thumb)
                            drawCircle(color = indicatorColor, radius = innerDot, center = thumb)
                        }
                    },
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(bottom = 2.dp)
                ) {
                    Text(
                        text = score.toString(),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = indicatorColor
                    )
                    StatusPill(label = tierLabel, tone = tierTone)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.credit_gauge_range_min),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkTertiary
                )
                Text(
                    text = stringResource(R.string.credit_gauge_range_max),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkTertiary
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.surfaceSunken)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = stringResource(R.string.credit_gauge_movers_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                CreditMoverRow(
                    text = stringResource(R.string.credit_mover_on_time),
                    tone = if (character.finance.onTimePaymentStreak > 0) Tone.POSITIVE else Tone.NEUTRAL
                )
                CreditMoverRow(
                    text = stringResource(R.string.credit_mover_payoff),
                    tone = Tone.POSITIVE
                )
                CreditMoverRow(
                    text = stringResource(
                        if (utilFraction > 0.70f) R.string.credit_mover_high_util else R.string.credit_mover_low_util
                    ),
                    tone = if (utilFraction > 0.70f) Tone.DANGER else Tone.INFO
                )
                CreditMoverRow(
                    text = stringResource(
                        if (character.finance.yearsSinceBankruptcy != null) {
                            R.string.credit_mover_bankruptcy
                        } else {
                            R.string.credit_mover_missed
                        }
                    ),
                    tone = if (character.finance.missedPaymentsCount > 0 || character.finance.yearsSinceBankruptcy != null) {
                        Tone.DANGER
                    } else {
                        Tone.MUTED
                    }
                )
            }
        }
    }
}

@Composable
private fun CreditMoverRow(
    text: String,
    tone: Tone
) {
    val tokens = MaishaKitTheme.tokens
    val dotColor = tokens.resolve(tone).accent
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.inkSecondary
        )
    }
}

/**
 * Interactive "My Place" Canvas diorama reflecting owned homes, vehicles, boats, private jets,
 * mortgage status, and a cozy renter view when no property is owned.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyPlaceDioramaCard(
    character: Character,
    onSelectAsset: (Asset) -> Unit,
    onBrowseHomes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val houses = remember(character.assets) {
        character.assets.filter { it.type == AssetType.HOUSE }.sortedByDescending { it.currentValue }
    }
    val vehicles = remember(character.assets) {
        character.assets.filter { it.type == AssetType.CAR || it.type == AssetType.MOTORBIKE }
            .sortedByDescending { it.currentValue }
    }
    val boats = remember(character.assets) {
        character.assets.filter { it.type == AssetType.BOAT }.sortedByDescending { it.currentValue }
    }
    val jets = remember(character.assets) {
        character.assets.filter { it.type == AssetType.PRIVATE_JET }.sortedByDescending { it.currentValue }
    }

    val primaryHouse = houses.firstOrNull()
    val primaryLand = remember(character.assets) {
        character.assets.filter { it.type == AssetType.LAND }.sortedByDescending { it.currentValue }.firstOrNull()
    }
    val primaryVehicle = vehicles.firstOrNull()
    val primaryBoat = boats.firstOrNull()
    val primaryJet = jets.firstOrNull()
    val isHomeowner = primaryHouse != null
    val allMortgagesPaid = houses.isNotEmpty() && houses.all { it.mortgageBalance == 0 }

    val homeTier = remember(primaryHouse, character.countryCode) {
        if (primaryHouse == null) 0 else {
            val scaledBase = primaryHouse.purchasePrice
            val thresholdMansion = EconomyScaler.scaleAmount(10_000_000, character.countryCode)
            val thresholdSuburban = EconomyScaler.scaleAmount(4_500_000, character.countryCode)
            val thresholdApartment = EconomyScaler.scaleAmount(2_000_000, character.countryCode)
            when {
                scaledBase >= thresholdMansion || primaryHouse.renovationLevel >= 3 -> 4
                scaledBase >= thresholdSuburban -> 3
                scaledBase >= thresholdApartment -> 2
                else -> 1
            }
        }
    }

    val skyTop = DioramaPalettes.skyTop(tokens.isDark)
    val skyBottom = DioramaPalettes.skyBottom(tokens.isDark)
    val sunColor = tokens.sunriseEnd
    val hillColor = DioramaPalettes.hill(tokens.isDark)
    val lawnColor = DioramaPalettes.lawn(tokens.isDark)
    val roadColor = DioramaPalettes.road(tokens.isDark)
    val waterColor = DioramaPalettes.water(tokens.isDark)
    val wallColor = DioramaPalettes.wall(tokens.isDark)
    val wallShadow = DioramaPalettes.wallShadow(tokens.isDark)
    val roofColor = tokens.sunriseStart
    val windowGlow = DioramaPalettes.windowGlow(tokens.isDark)
    val vehicleSwatch = primaryVehicle?.let { AssetPaintPalettes.swatchFor(resolvePaintVariantForOwnedAsset(it)) }
    val homeSwatch = primaryHouse?.let { AssetPaintPalettes.swatchFor(resolvePaintVariantForOwnedAsset(it)) }
    val boatSwatch = primaryBoat?.let { AssetPaintPalettes.swatchFor(resolvePaintVariantForOwnedAsset(it)) }
    val resolvedWallColor = homeSwatch?.let {
        androidx.compose.ui.graphics.lerp(wallColor, it.bodyLight, 0.22f)
    } ?: wallColor
    val carColor = vehicleSwatch?.bodyLight ?: tokens.info.accent
    val boatColor = boatSwatch?.bodyLight ?: tokens.neutral.surfaceOrAccent(tokens)
    val jetColor = DioramaPalettes.jet(tokens.isDark)

    val sceneDesc = if (primaryHouse != null) {
        primaryHouse.name
    } else {
        stringResource(R.string.my_place_renter_headline)
    }
    val dioramaCd = stringResource(R.string.my_place_diorama_cd_fmt, sceneDesc)

    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = LedgeCardVariant.RAISED,
        tone = Tone.WARM,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionHeader(
                title = stringResource(R.string.my_place_title),
                subtitle = if (primaryHouse != null) {
                    stringResource(
                        R.string.my_place_homeowner_subtitle_fmt,
                        primaryHouse.name,
                        character.assets.size
                    )
                } else {
                    stringResource(R.string.my_place_renter_headline)
                },
                icon = AppIcons.RealEstate,
                tone = Tone.WARM
            )

            if (isHomeowner) {
                StatusPill(
                    label = stringResource(
                        if (allMortgagesPaid) {
                            R.string.my_place_mortgage_paid_badge
                        } else {
                            R.string.my_place_mortgaged_badge
                        }
                    ),
                    tone = if (allMortgagesPaid) Tone.POSITIVE else Tone.WARNING,
                    leadingIcon = AppIcons.LicenseBadge
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .semantics { contentDescription = dioramaCd }
            ) {
                val maxW = maxWidth
                val maxH = maxHeight
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val w = size.width
                            val h = size.height
                            val horizonY = h * 0.62f
                            val skyBrush = Brush.verticalGradient(
                                colors = listOf(skyTop, skyBottom),
                                startY = 0f,
                                endY = horizonY
                            )
                            val hillPath = Path().apply {
                                moveTo(0f, horizonY)
                                quadraticTo(w * 0.28f, horizonY - h * 0.14f, w * 0.58f, horizonY - h * 0.02f)
                                quadraticTo(w * 0.80f, horizonY + h * 0.05f, w, horizonY - h * 0.09f)
                                lineTo(w, horizonY + 8f)
                                lineTo(0f, horizonY + 8f)
                                close()
                            }
                            val roofPath = Path()
                            val jetPath = Path()
                            val boatPath = Path()

                            // Build house roof silhouette once per cache invalidation
                            val houseLeft = w * 0.08f
                            val houseBaseY = horizonY + h * 0.12f
                            when (homeTier) {
                                0 -> { // Cozy Renter Apartment
                                    val bw = w * 0.30f
                                    val bh = h * 0.36f
                                    roofPath.moveTo(houseLeft - 4f, houseBaseY - bh)
                                    roofPath.lineTo(houseLeft + bw + 4f, houseBaseY - bh)
                                    roofPath.lineTo(houseLeft + bw, houseBaseY - bh - h * 0.05f)
                                    roofPath.lineTo(houseLeft, houseBaseY - bh - h * 0.05f)
                                    roofPath.close()
                                }
                                1, 2 -> { // Cottage / 1BR pitched roof
                                    val bw = if (homeTier == 1) w * 0.26f else w * 0.32f
                                    val bh = if (homeTier == 1) h * 0.24f else h * 0.30f
                                    roofPath.moveTo(houseLeft - 8f, houseBaseY - bh)
                                    roofPath.lineTo(houseLeft + bw * 0.5f, houseBaseY - bh - h * 0.13f)
                                    roofPath.lineTo(houseLeft + bw + 8f, houseBaseY - bh)
                                    roofPath.close()
                                }
                                else -> { // Suburban Estate / Villa
                                    val bw = if (homeTier == 3) w * 0.36f else w * 0.44f
                                    val bh = if (homeTier == 3) h * 0.31f else h * 0.36f
                                    roofPath.moveTo(houseLeft - 10f, houseBaseY - bh)
                                    roofPath.lineTo(houseLeft + bw * 0.45f, houseBaseY - bh - h * 0.15f)
                                    roofPath.lineTo(houseLeft + bw + 10f, houseBaseY - bh)
                                    roofPath.close()
                                }
                            }

                            if (primaryBoat != null) {
                                val waterX = w * 0.65f
                                val boatY = h * 0.78f
                                boatPath.moveTo(waterX + w * 0.04f, boatY)
                                boatPath.lineTo(waterX + w * 0.27f, boatY)
                                boatPath.lineTo(waterX + w * 0.23f, boatY + h * 0.07f)
                                boatPath.lineTo(waterX + w * 0.07f, boatY + h * 0.07f)
                                boatPath.close()
                            }

                            if (primaryJet != null) {
                                val jx = w * 0.67f
                                val jy = h * 0.16f
                                jetPath.moveTo(jx, jy)
                                jetPath.lineTo(jx + w * 0.20f, jy - h * 0.03f)
                                jetPath.lineTo(jx + w * 0.25f, jy)
                                jetPath.lineTo(jx + w * 0.20f, jy + h * 0.03f)
                                jetPath.lineTo(jx + w * 0.07f, jy + h * 0.02f)
                                jetPath.lineTo(jx + w * 0.02f, jy + h * 0.08f)
                                jetPath.lineTo(jx - w * 0.02f, jy + h * 0.02f)
                                jetPath.close()
                            }

                            onDrawBehind {
                                // Sky + Sunrise Sun positioned clear of rooftop & jet lane
                                drawRect(brush = skyBrush, size = Size(w, horizonY))
                                drawCircle(
                                    color = sunColor.copy(alpha = 0.22f),
                                    radius = h * 0.16f,
                                    center = Offset(w * 0.49f, h * 0.25f)
                                )
                                drawCircle(
                                    color = sunColor,
                                    radius = h * 0.09f,
                                    center = Offset(w * 0.49f, h * 0.25f)
                                )

                                // Hills + Foreground Lawn + Driveway
                                drawPath(hillPath, color = hillColor)
                                drawRect(
                                    color = lawnColor,
                                    topLeft = Offset(0f, horizonY),
                                    size = Size(w, h - horizonY)
                                )
                                drawRect(
                                    color = roadColor,
                                    topLeft = Offset(0f, h * 0.77f),
                                    size = Size(if (primaryBoat != null) w * 0.66f else w, h * 0.17f)
                                )

                                // Waterfront bay strip on right when a boat is owned
                                if (primaryBoat != null) {
                                    drawRoundRect(
                                        color = waterColor,
                                        topLeft = Offset(w * 0.62f, h * 0.71f),
                                        size = Size(w * 0.39f, h * 0.29f),
                                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                                    )
                                }

                                // Building silhouette
                                val bw = when (homeTier) {
                                    0 -> w * 0.30f
                                    1 -> w * 0.26f
                                    2 -> w * 0.32f
                                    3 -> w * 0.36f
                                    else -> w * 0.44f
                                }
                                val bh = when (homeTier) {
                                    0 -> h * 0.36f
                                    1 -> h * 0.24f
                                    2 -> h * 0.30f
                                    3 -> h * 0.31f
                                    else -> h * 0.36f
                                }
                                drawRoundRect(
                                    color = resolvedWallColor,
                                    topLeft = Offset(houseLeft, houseBaseY - bh),
                                    size = Size(bw, bh),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                                drawRect(
                                    color = wallShadow,
                                    topLeft = Offset(houseLeft + bw * 0.74f, houseBaseY - bh),
                                    size = Size(bw * 0.26f, bh)
                                )
                                drawPath(roofPath, color = roofColor)
                                // Door + glowing windows
                                drawRoundRect(
                                    color = roofColor.copy(alpha = 0.85f),
                                    topLeft = Offset(houseLeft + bw * 0.34f, houseBaseY - h * 0.11f),
                                    size = Size(bw * 0.16f, h * 0.11f),
                                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                )
                                val rows = if (homeTier == 0 || homeTier >= 2) 2 else 1
                                for (r in 0 until rows) {
                                    for (c in 0..1) {
                                        drawRoundRect(
                                            color = windowGlow,
                                            topLeft = Offset(
                                                houseLeft + bw * (0.14f + c * 0.38f),
                                                houseBaseY - bh + h * (0.06f + r * 0.11f)
                                            ),
                                            size = Size(bw * 0.16f, h * 0.065f),
                                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                        )
                                    }
                                }

                                // Vehicle silhouettes on driveway
                                if (primaryVehicle != null) {
                                    val vx = if (primaryBoat != null) w * 0.44f else w * 0.58f
                                    val vy = h * 0.74f
                                    if (primaryVehicle.type == AssetType.CAR) {
                                        drawRoundRect(
                                            color = carColor,
                                            topLeft = Offset(vx, vy),
                                            size = Size(w * 0.15f, h * 0.075f),
                                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                        )
                                        drawRoundRect(
                                            color = windowGlow,
                                            topLeft = Offset(vx + w * 0.03f, vy - h * 0.04f),
                                            size = Size(w * 0.085f, h * 0.045f),
                                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                        )
                                        drawCircle(tokens.inkPrimary, 4.5.dp.toPx(), Offset(vx + w * 0.035f, vy + h * 0.075f))
                                        drawCircle(tokens.inkPrimary, 4.5.dp.toPx(), Offset(vx + w * 0.115f, vy + h * 0.075f))
                                    } else {
                                        // Motorbike silhouette
                                        drawLine(
                                            color = carColor,
                                            start = Offset(vx + w * 0.02f, vy + h * 0.055f),
                                            end = Offset(vx + w * 0.09f, vy + h * 0.015f),
                                            strokeWidth = 3.5.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                        drawCircle(tokens.inkPrimary, 4.dp.toPx(), Offset(vx + w * 0.02f, vy + h * 0.07f))
                                        drawCircle(tokens.inkPrimary, 4.dp.toPx(), Offset(vx + w * 0.095f, vy + h * 0.07f))
                                    }
                                }

                                // Boat / Luxury Yacht silhouette on bay
                                if (primaryBoat != null) {
                                    drawPath(boatPath, color = boatColor)
                                    val waterX = w * 0.65f
                                    val boatY = h * 0.78f
                                    drawRoundRect(
                                        color = tokens.brand.accent,
                                        topLeft = Offset(waterX + w * 0.09f, boatY - h * 0.055f),
                                        size = Size(w * 0.11f, h * 0.055f),
                                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                    )
                                }

                                // Private Jet silhouette across upper sky
                                if (primaryJet != null) {
                                    drawLine(
                                        color = wallColor.copy(alpha = 0.72f),
                                        start = Offset(w * 0.56f, h * 0.18f),
                                        end = Offset(w * 0.66f, h * 0.16f),
                                        strokeWidth = 2.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                    drawPath(jetPath, color = jetColor)
                                }
                            }
                        }
                )

                // Direct 48dp accessible hit regions mapped over scene objects
                if (primaryHouse != null) {
                    val inspectHomeCd = stringResource(R.string.my_place_tap_object_fmt, primaryHouse.name)
                    Box(
                        modifier = Modifier
                            .padding(start = maxW * 0.07f, top = maxH * 0.26f)
                            .size(width = maxW * 0.40f, height = maxH * 0.50f)
                            .semantics {
                                role = Role.Button
                                contentDescription = inspectHomeCd
                            }
                            .clickable { onSelectAsset(primaryHouse) }
                    )
                }
                if (primaryVehicle != null) {
                    val inspectVehCd = stringResource(R.string.my_place_tap_object_fmt, primaryVehicle.name)
                    val vxFraction = if (primaryBoat != null) 0.40f else 0.54f
                    Box(
                        modifier = Modifier
                            .padding(start = maxW * vxFraction, top = maxH * 0.56f)
                            .size(width = 64.dp, height = 56.dp)
                            .semantics {
                                role = Role.Button
                                contentDescription = inspectVehCd
                            }
                            .clickable { onSelectAsset(primaryVehicle) }
                    )
                }
                if (primaryBoat != null) {
                    val inspectBoatCd = stringResource(R.string.my_place_tap_object_fmt, primaryBoat.name)
                    Box(
                        modifier = Modifier
                            .padding(start = maxW * 0.66f, top = maxH * 0.62f)
                            .size(width = 76.dp, height = 56.dp)
                            .semantics {
                                role = Role.Button
                                contentDescription = inspectBoatCd
                            }
                            .clickable { onSelectAsset(primaryBoat) }
                    )
                }
                if (primaryJet != null) {
                    val inspectJetCd = stringResource(R.string.my_place_tap_object_fmt, primaryJet.name)
                    Box(
                        modifier = Modifier
                            .padding(start = maxW * 0.60f, top = maxH * 0.04f)
                            .size(width = 76.dp, height = 52.dp)
                            .semantics {
                                role = Role.Button
                                contentDescription = inspectJetCd
                            }
                            .clickable { onSelectAsset(primaryJet) }
                    )
                }
            }

            if (primaryHouse == null && character.assets.isEmpty()) {
                Text(
                    text = stringResource(R.string.my_place_renter_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
                if (character.age >= 18) {
                    LedgeButton(
                        text = stringResource(R.string.my_place_renter_cta),
                        onClick = onBrowseHomes,
                        variant = LedgeButtonVariant.SECONDARY,
                        size = LedgeButtonSize.SMALL,
                        leadingIcon = AppIcons.RealEstate,
                        fillMaxWidth = true
                    )
                } else {
                    AgeLockChip(requiredAge = 18, unlocked = false)
                }
            } else {
                Text(
                    text = stringResource(R.string.my_place_tap_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkTertiary
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOfNotNull(primaryHouse, primaryLand, primaryVehicle, primaryBoat, primaryJet).forEach { asset ->
                        val miniArchetype = resolveArchetypeForOwnedAsset(asset)
                        val miniPaint = resolvePaintVariantForOwnedAsset(asset)
                        val chipTone = if (asset.type == AssetType.HOUSE && asset.mortgageBalance == 0) {
                            Tone.POSITIVE
                        } else {
                            Tone.INFO
                        }
                        val chipColors = tokens.resolve(chipTone)
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(chipColors.container)
                                .border(
                                    androidx.compose.foundation.BorderStroke(1.dp, chipColors.border),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelectAsset(asset) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(modifier = Modifier.size(28.dp)) {
                                AssetIllustrationView(
                                    archetype = miniArchetype,
                                    detail = AssetDetailLevel.THUMBNAIL_56,
                                    paintIndex = miniPaint,
                                    condition = asset.condition,
                                    countryCode = character.countryCode,
                                    catalogId = asset.catalogId.orEmpty()
                                )
                            }
                            Text(
                                text = asset.name,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = chipColors.onContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean, generic bank-wallet card representing the player's local country financial instrument
 * (e.g. SACCO / Chama, 401(k), Stocks & Shares ISA, UPI) without real logos or brand colors.
 */
@Composable
fun CountryInstrumentWalletCard(
    character: Character,
    onOpenWallet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val profile = CountryCatalog.financeProfileFor(character.countryCode)
    val instrument = profile.primaryInstrument
    val balance = character.finance.countryInstrumentBalance
    val minDeposit = EconomyScaler.scaleAmount(instrument.minimumDepositKenya, character.countryCode)

    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = LedgeCardVariant.TINTED,
        tone = Tone.INFO,
        onClick = onOpenWallet,
        contentDescription = "${instrument.localName}: ${formatMoney(balance, character.countryCode)}"
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(tokens.info.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.forAssetCategory(AssetCategoryIcon.BANKING_SAVINGS),
                            contentDescription = null,
                            tint = tokens.info.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.country_finance_wallet_badge),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = tokens.info.accent
                        )
                        Text(
                            text = instrument.localName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                CountryFlag(countryCode = character.countryCode, size = 24.dp)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.surface)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.country_finance_invested_balance),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkTertiary
                    )
                    Text(
                        text = formatMoney(balance, character.countryCode),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.inkPrimary
                    )
                }
                StatusPill(
                    label = "${(instrument.annualYieldPercent * 100).toInt()}% APY",
                    tone = Tone.POSITIVE
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = instrument.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkSecondary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(
                        R.string.country_finance_min_deposit,
                        formatCompactMoney(minDeposit, character.countryCode)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.info.accent
                )
            }
        }
    }
}

private fun com.maisha.game.ui.theme.ToneColors.surfaceOrAccent(
    tokens: com.maisha.game.ui.theme.MaishaKitTokens
): Color = DioramaPalettes.boatHull(tokens.isDark)
