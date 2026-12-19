package com.maisha.game.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.ExamNames
import com.maisha.game.data.model.CareerState
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.JobLadder
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.domain.career.CareerGraphService
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.PeopleCareerVisualPalettes
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatCompactMoney
import com.maisha.game.util.formatMoney
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Stepping-stone academic progress path showing grade/form progression from entry
 * to the localized country exit exam gate (using [ExamNames] and CountryCatalog).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SchoolStagePath(
    stage: SchoolStage,
    currentGrade: Int,
    countryCode: String,
    kcpePassed: Boolean?,
    kcseGrade: String?,
    universityYears: Int = 4,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val totalSteps = when (stage) {
        SchoolStage.PRIMARY -> 8
        SchoolStage.SECONDARY -> 4
        SchoolStage.UNIVERSITY -> universityYears.coerceIn(2, 6)
        else -> 4
    }
    val clampedStep = currentGrade.coerceIn(1, totalSteps)
    val pathTitle = when (stage) {
        SchoolStage.PRIMARY -> stringResource(R.string.school_path_primary_label)
        SchoolStage.SECONDARY -> stringResource(R.string.school_path_secondary_label)
        SchoolStage.UNIVERSITY -> stringResource(R.string.school_path_university_label)
        else -> stringResource(R.string.school_path_header)
    }
    val stepProgressLabel = when (stage) {
        SchoolStage.PRIMARY -> stringResource(R.string.school_path_grade_fmt, clampedStep, totalSteps)
        SchoolStage.SECONDARY -> stringResource(R.string.school_path_form_fmt, clampedStep, totalSteps)
        else -> stringResource(R.string.school_path_year_fmt, clampedStep, totalSteps)
    }
    val startStepLabel = when (stage) {
        SchoolStage.PRIMARY -> stringResource(R.string.school_path_grade_short_fmt, 1)
        SchoolStage.SECONDARY -> stringResource(R.string.school_path_form_short_fmt, 1)
        else -> stringResource(R.string.school_path_year_short_fmt, 1)
    }
    val currentShortLabel = when (stage) {
        SchoolStage.PRIMARY -> stringResource(R.string.school_path_grade_short_fmt, clampedStep)
        SchoolStage.SECONDARY -> stringResource(R.string.school_path_form_short_fmt, clampedStep)
        else -> stringResource(R.string.school_path_year_short_fmt, clampedStep)
    }

    val examName = when (stage) {
        SchoolStage.PRIMARY -> ExamNames.primaryExamName(countryCode)
        SchoolStage.SECONDARY -> ExamNames.secondaryExamName(countryCode)
        else -> stringResource(R.string.edu_req_degree)
    }
    val examPassed = when (stage) {
        SchoolStage.PRIMARY -> kcpePassed == true
        SchoolStage.SECONDARY -> !kcseGrade.isNullOrBlank()
        else -> false
    }
    val gateText = if (examPassed) {
        stringResource(R.string.school_path_exam_passed_fmt, examName)
    } else {
        stringResource(R.string.school_path_exam_gate_fmt, examName)
    }
    val cdText = stringResource(R.string.school_path_cd_fmt, pathTitle, clampedStep, totalSteps, gateText)

    val brandColor = tokens.brand.accent
    val positiveColor = tokens.positive.accent
    val warmColor = tokens.warm.accent
    val trackBg = tokens.surfaceSunken
    val nodeSurface = tokens.surfaceElevated
    val hairlineColor = tokens.hairline

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.surfaceSunken.copy(alpha = 0.72f))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = cdText
            },
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "$pathTitle · $stepProgressLabel",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .align(Alignment.CenterVertically)
            )
            StatusPill(
                label = gateText,
                tone = if (examPassed) Tone.POSITIVE else Tone.WARM,
                leadingIcon = AppIcons.Exam,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .drawWithCache {
                    val horizontalInset = 18.dp.toPx()
                    val pathAmplitude = 4.dp.toPx()
                    val archHalfW = 9.5.dp.toPx()
                    val archHeight = 20.dp.toPx()
                    val stoneW = 11.dp.toPx()
                    val stoneH = 7.dp.toPx()
                    val pathSpline = Path()
                    val progressSpline = Path()
                    val archPath = Path()
                    val keystoneColor = if (examPassed) positiveColor else PeopleCareerVisualPalettes.SchoolArchKeystone

                    onDrawBehind {
                        val centerY = size.height * 0.58f
                        val usableWidth = (size.width - horizontalInset * 2f).coerceAtLeast(1f)
                        val segments = totalSteps.coerceAtLeast(1)
                        val startX = horizontalInset
                        val endX = startX + usableWidth

                        fun stoneY(t: Float): Float = centerY + sin(t * Math.PI.toFloat() * 2f) * pathAmplitude

                        // Curved gravel track behind stepping stones
                        pathSpline.reset()
                        for (i in 0..24) {
                            val t = i / 24f
                            val px = startX + usableWidth * t
                            val py = stoneY(t)
                            if (i == 0) pathSpline.moveTo(px, py) else pathSpline.lineTo(px, py)
                        }
                        drawPath(
                            path = pathSpline,
                            color = trackBg,
                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Completed trail
                        val progressRatio = ((clampedStep - 1).toFloat() / segments.toFloat()).coerceIn(0f, 1f)
                        if (progressRatio > 0f) {
                            progressSpline.reset()
                            val stepsDraw = 20
                            for (i in 0..stepsDraw) {
                                val t = (i.toFloat() / stepsDraw.toFloat()) * progressRatio
                                val px = startX + usableWidth * t
                                val py = stoneY(t)
                                if (i == 0) progressSpline.moveTo(px, py) else progressSpline.lineTo(px, py)
                            }
                            drawPath(
                                path = progressSpline,
                                color = positiveColor,
                                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        // Cobble stepping stones along the path
                        for (step in 1..totalSteps) {
                            val t = (step - 1).toFloat() / segments.toFloat()
                            val x = startX + usableWidth * t
                            val y = stoneY(t)
                            val isPast = step < clampedStep
                            val isCurrent = step == clampedStep
                            val topLeft = Offset(x - stoneW * 0.5f, y - stoneH * 0.5f)
                            val stoneSize = Size(stoneW, stoneH)
                            val cr = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                            when {
                                isCurrent -> {
                                    drawCircle(
                                        color = brandColor.copy(alpha = 0.24f),
                                        radius = 12.dp.toPx(),
                                        center = Offset(x, y)
                                    )
                                    drawRoundRect(
                                        color = brandColor,
                                        topLeft = topLeft,
                                        size = stoneSize,
                                        cornerRadius = cr
                                    )
                                    drawCircle(
                                        color = nodeSurface,
                                        radius = 2.4.dp.toPx(),
                                        center = Offset(x, y)
                                    )
                                }
                                isPast -> {
                                    drawRoundRect(
                                        color = positiveColor,
                                        topLeft = topLeft,
                                        size = stoneSize,
                                        cornerRadius = cr
                                    )
                                }
                                else -> {
                                    drawRoundRect(
                                        color = PeopleCareerVisualPalettes.SchoolArchStone.copy(alpha = 0.65f),
                                        topLeft = topLeft,
                                        size = stoneSize,
                                        cornerRadius = cr
                                    )
                                    drawRoundRect(
                                        color = hairlineColor,
                                        topLeft = topLeft,
                                        size = stoneSize,
                                        cornerRadius = cr,
                                        style = Stroke(width = 1.2.dp.toPx())
                                    )
                                }
                            }
                        }

                        // Exam milestone stone archway straddling endX
                        val baseY = stoneY(1f) + 4.dp.toPx()
                        val leftColX = endX - archHalfW
                        val rightColX = endX + archHalfW
                        val springY = baseY - archHeight * 0.52f
                        val crownY = baseY - archHeight

                        archPath.reset()
                        archPath.moveTo(leftColX, baseY)
                        archPath.lineTo(leftColX, springY)
                        archPath.cubicTo(leftColX, crownY, rightColX, crownY, rightColX, springY)
                        archPath.lineTo(rightColX, baseY)

                        drawPath(
                            path = archPath,
                            color = PeopleCareerVisualPalettes.SchoolArchStone,
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Butt)
                        )
                        // Keystone crest at top of exam arch
                        drawRoundRect(
                            color = keystoneColor,
                            topLeft = Offset(endX - 3.dp.toPx(), crownY - 2.5.dp.toPx()),
                            size = Size(6.dp.toPx(), 5.dp.toPx()),
                            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                        )
                    }
                }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = startStepLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = tokens.inkTertiary
            )
            Text(
                text = currentShortLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = tokens.brand.accent
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Exam,
                    contentDescription = null,
                    tint = if (examPassed) tokens.positive.accent else tokens.warm.accent,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = examName,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (examPassed) tokens.positive.accent else tokens.warm.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Circular ring gauge displaying GPA or University Degree completion percentage
 * with crisp vector stroke and tabular numerals.
 */
@Composable
fun CircularRingGauge(
    progress: Float,
    centerValue: String,
    centerLabel: String,
    accentColor: Color,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    strokeWidth: Dp = 7.dp
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val clamped = progress.coerceIn(0f, 1f)
    val animatedSweep by animateFloatAsState(
        targetValue = clamped * 360f,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "ringGaugeSweep"
    )
    val trackColor = tokens.surfaceSunken

    Box(
        modifier = modifier
            .size(size)
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val strokePx = strokeWidth.toPx()
                    val strokeStyle = Stroke(width = strokePx, cap = StrokeCap.Round)
                    val inset = strokePx / 2f + 1.dp.toPx()
                    val topLeft = Offset(inset, inset)
                    val arcSize = Size(
                        width = (this.size.width - inset * 2f).coerceAtLeast(1f),
                        height = (this.size.height - inset * 2f).coerceAtLeast(1f)
                    )
                    onDrawBehind {
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = strokeStyle
                        )
                        if (animatedSweep > 0.5f) {
                            drawArc(
                                color = accentColor,
                                startAngle = -90f,
                                sweepAngle = animatedSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = strokeStyle
                            )
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = centerValue,
                    style = TabularFigures.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary
                    ),
                    maxLines = 1
                )
                Text(
                    text = centerLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.inkSecondary
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * 6-rank corporate career road (`Entry` -> `Mid` -> `Senior` -> `Lead` -> `Director` -> `Executive`).
 * Staggers odd/even labels above and below the road so all 6 rank names fit cleanly without
 * ellipsis or overlap at 360dp and 1.3x font scale.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareerSixRankRoad(
    activeTierIndex: Int,
    currentLevel: Int,
    maxLevel: Int,
    modifier: Modifier = Modifier,
    currentSalary: Int? = null,
    countryCode: String? = null
) {
    val tokens = MaishaKitTheme.tokens
    val skipMotion = LocalReducedMotion.current || LocalPerformanceTier.current == PerformanceTier.LOW
    val tierLabels = listOf(
        stringResource(R.string.career_tier_entry),
        stringResource(R.string.career_tier_mid),
        stringResource(R.string.career_tier_senior),
        stringResource(R.string.career_tier_lead),
        stringResource(R.string.career_tier_director),
        stringResource(R.string.career_tier_exec)
    )
    val clampedTier = activeTierIndex.coerceIn(0, tierLabels.lastIndex)
    val animatedTier by animateFloatAsState(
        targetValue = clampedTier.toFloat(),
        animationSpec = if (skipMotion) {
            snap()
        } else {
            tween(durationMillis = 520, easing = FastOutSlowInEasing)
        },
        label = "careerRoadAvatarWalk"
    )
    val brandColor = tokens.brand.accent
    val positiveColor = tokens.positive.accent
    val nodeSurface = tokens.surfaceElevated
    val fogColor = tokens.surfaceElevated.copy(alpha = 0.78f)
    val borderColor = tokens.hairline
    val tierFactors = listOf(0.55f, 0.80f, 1.00f, 1.35f, 1.85f, 2.50f)
    val currentFactor = tierFactors[clampedTier].coerceAtLeast(0.4f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.surfaceSunken.copy(alpha = 0.65f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.career_rank_road_header),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.inkSecondary
            )
            StatusPill(
                label = "${tierLabels[clampedTier]} · ${
                    stringResource(R.string.career_rank_rung_fmt, currentLevel.coerceAtLeast(1), maxLevel.coerceAtLeast(1))
                }",
                tone = Tone.BRAND
            )
        }

        // Top staggered labels: Entry (0), Senior (2), Director (4)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 68.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(0, 2, 4).forEach { idx ->
                val isCurrent = idx == clampedTier
                val isPast = idx < clampedTier
                Text(
                    text = tierLabels[idx],
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = when {
                        isCurrent -> brandColor
                        isPast -> positiveColor
                        else -> tokens.inkTertiary
                    },
                    textAlign = when (idx) {
                        0 -> TextAlign.Start
                        else -> TextAlign.Center
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Winding S-bend asphalt vector road with signposts, fogged future ranks & walking token
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(68.dp)
                    .drawWithCache {
                        val count = 6
                        val padH = 16.dp.toPx()
                        val upperY = size.height * 0.34f
                        val lowerY = size.height * 0.72f
                        val usable = (size.width - padH * 2f).coerceAtLeast(1f)
                        val stepW = usable / (count - 1).toFloat()
                        val waypoints = List(count) { idx ->
                            Offset(
                                x = padH + stepW * idx,
                                y = if (idx % 2 == 0) upperY else lowerY
                            )
                        }
                        val fullRoad = Path().apply {
                            moveTo(waypoints[0].x, waypoints[0].y)
                            for (i in 0 until waypoints.lastIndex) {
                                val a = waypoints[i]
                                val b = waypoints[i + 1]
                                val midX = (a.x + b.x) * 0.5f
                                cubicTo(midX, a.y, midX, b.y, b.x, b.y)
                            }
                        }
                        val stripeEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()), 0f)
                        val roadWidthPx = 11.dp.toPx()
                        val stripeWidthPx = 1.6.dp.toPx()

                        fun evalCurve(tGlobal: Float): Offset {
                            val clamped = tGlobal.coerceIn(0f, (count - 1).toFloat())
                            val seg = floor(clamped).toInt().coerceIn(0, count - 2)
                            val localT = clamped - seg
                            val a = waypoints[seg]
                            val b = waypoints[seg + 1]
                            val midX = (a.x + b.x) * 0.5f
                            val u = 1f - localT
                            val tt = localT * localT
                            val uu = u * u
                            val x = uu * u * a.x + 3f * uu * localT * midX + 3f * u * tt * midX + tt * localT * b.x
                            val y = uu * u * a.y + 3f * uu * localT * a.y + 3f * u * tt * b.y + tt * localT * b.y
                            return Offset(x, y)
                        }

                        val completedTrail = Path()

                        onDrawBehind {
                            // Road base tarmac + dashed center stripe
                            drawPath(
                                path = fullRoad,
                                color = PeopleCareerVisualPalettes.CareerRoadAsphalt,
                                style = Stroke(width = roadWidthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            drawPath(
                                path = fullRoad,
                                color = PeopleCareerVisualPalettes.CareerRoadStripe,
                                style = Stroke(
                                    width = stripeWidthPx,
                                    cap = StrokeCap.Round,
                                    pathEffect = stripeEffect
                                )
                            )

                            // Completed gradient progress overlay up to animatedTier
                            if (animatedTier > 0.02f) {
                                completedTrail.reset()
                                val samples = 24
                                for (s in 0..samples) {
                                    val pt = evalCurve((s / samples.toFloat()) * animatedTier)
                                    if (s == 0) completedTrail.moveTo(pt.x, pt.y) else completedTrail.lineTo(pt.x, pt.y)
                                }
                                drawPath(
                                    path = completedTrail,
                                    color = positiveColor,
                                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }

                            // Signposts & rank nodes along bends
                            waypoints.forEachIndexed { idx, pt ->
                                val postDir = if (idx % 2 == 0) -1f else 1f
                                val postEndY = pt.y + postDir * 12.dp.toPx()
                                val isLocked = idx > clampedTier
                                val isPast = idx < clampedTier

                                // Wooden signpost pole & signboard
                                drawLine(
                                    color = if (isLocked) borderColor else PeopleCareerVisualPalettes.SignpostWood,
                                    start = Offset(pt.x, pt.y),
                                    end = Offset(pt.x, postEndY),
                                    strokeWidth = 2.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                drawRoundRect(
                                    color = when {
                                        idx == clampedTier -> brandColor
                                        isPast -> positiveColor
                                        else -> nodeSurface
                                    },
                                    topLeft = Offset(pt.x - 5.dp.toPx(), postEndY - 3.dp.toPx()),
                                    size = Size(10.dp.toPx(), 6.dp.toPx()),
                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                )

                                // Base milestone node
                                drawCircle(
                                    color = if (isPast) positiveColor else nodeSurface,
                                    radius = 4.5.dp.toPx(),
                                    center = pt
                                )
                                if (isLocked) {
                                    drawCircle(
                                        color = borderColor,
                                        radius = 4.5.dp.toPx(),
                                        center = pt,
                                        style = Stroke(width = 1.2.dp.toPx())
                                    )
                                    // Veil locked ranks in layered soft fog clouds
                                    drawCircle(
                                        color = fogColor,
                                        radius = 10.dp.toPx(),
                                        center = Offset(pt.x, pt.y)
                                    )
                                    drawCircle(
                                        color = fogColor,
                                        radius = 7.dp.toPx(),
                                        center = Offset(pt.x - 5.dp.toPx(), pt.y + 2.dp.toPx())
                                    )
                                    drawCircle(
                                        color = fogColor,
                                        radius = 6.5.dp.toPx(),
                                        center = Offset(pt.x + 5.dp.toPx(), pt.y - 2.dp.toPx())
                                    )
                                }
                            }

                            // Player avatar token walking along curved road
                            val tokenPos = evalCurve(animatedTier)
                            drawCircle(
                                color = brandColor.copy(alpha = 0.28f),
                                radius = 11.5.dp.toPx(),
                                center = tokenPos
                            )
                            drawCircle(
                                color = nodeSurface,
                                radius = 8.dp.toPx(),
                                center = tokenPos
                            )
                            drawCircle(
                                color = brandColor,
                                radius = 6.8.dp.toPx(),
                                center = tokenPos
                            )
                            // Crisp silhouette head + shoulders inside walking token
                            drawCircle(
                                color = nodeSurface,
                                radius = 2.dp.toPx(),
                                center = Offset(tokenPos.x, tokenPos.y - 2.dp.toPx())
                            )
                            drawArc(
                                color = nodeSurface,
                                startAngle = 180f,
                                sweepAngle = 180f,
                                useCenter = true,
                                topLeft = Offset(tokenPos.x - 3.6.dp.toPx(), tokenPos.y + 0.2.dp.toPx()),
                                size = Size(7.2.dp.toPx(), 5.dp.toPx())
                            )
                        }
                    }
            )

            // Vertical Salary Ladder beside the winding road
            SalaryLadderColumn(
                clampedTier = clampedTier,
                tierFactors = tierFactors,
                currentFactor = currentFactor,
                currentSalary = currentSalary,
                countryCode = countryCode,
                modifier = Modifier.width(60.dp)
            )
        }

        // Bottom staggered labels: Mid (1), Lead (3), Executive (5)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 68.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(1, 3, 5).forEach { idx ->
                val isCurrent = idx == clampedTier
                val isPast = idx < clampedTier
                Text(
                    text = tierLabels[idx],
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = when {
                        isCurrent -> brandColor
                        isPast -> positiveColor
                        else -> tokens.inkTertiary
                    },
                    textAlign = when (idx) {
                        5 -> TextAlign.End
                        else -> TextAlign.Center
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SalaryLadderColumn(
    clampedTier: Int,
    tierFactors: List<Float>,
    currentFactor: Float,
    currentSalary: Int?,
    countryCode: String?,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val rungTiers = listOf(5, 2, 0)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(tokens.surfaceElevated.copy(alpha = 0.85f))
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        horizontalAlignment = Alignment.End
    ) {
        rungTiers.forEach { rungIdx ->
            val factor = tierFactors[rungIdx]
            val isReached = clampedTier >= rungIdx
            val label = if (currentSalary != null && !countryCode.isNullOrBlank()) {
                val est = ((currentSalary.toDouble() / currentFactor) * factor).roundToInt().coerceAtLeast(100)
                formatCompactMoney(est, countryCode)
            } else {
                "x${((factor * 10f).roundToInt() / 10f)}"
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (clampedTier == rungIdx) 7.dp else 5.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(
                            when {
                                clampedTier == rungIdx -> tokens.brand.accent
                                isReached -> tokens.positive.accent
                                else -> tokens.hairline
                            }
                        )
                )
                Text(
                    text = label,
                    style = TabularFigures.copy(
                        fontSize = 9.sp,
                        fontWeight = if (isReached) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isReached) tokens.inkPrimary else tokens.inkTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Pure-UI helper deriving a deterministic annual salary curve across progression rungs
 * from entry earnings up to the current salary and next projected promotion bracket.
 */
fun buildSalaryTrajectory(job: Job, career: CareerState): List<Int> {
    val maxLevel = CareerGraphService.maxLevelForCareer(career, job).coerceAtLeast(1)
    val level = job.level.coerceIn(1, maxLevel)
    val points = mutableListOf<Int>()
    // Walk backward across completed career levels so the sparkline rises naturally into current salary
    var cursor = job.baseSalary.toDouble()
    val reverseSteps = mutableListOf(job.baseSalary)
    val stepCount = (level - 1).coerceAtLeast(1)
    for (i in 0 until stepCount) {
        cursor = (cursor / 1.19).coerceAtLeast(1_000.0)
        reverseSteps.add(0, cursor.roundToInt())
    }
    points.addAll(reverseSteps)
    if (career.yearsAtCurrentJob >= 2 && points.size < 4) {
        // Show steady tenure points with subtle merit creep before current salary
        val mid = ((points.last() * 0.96).roundToInt()).coerceAtLeast(points.first())
        points.add(points.lastIndex, mid)
    }
    if (level < maxLevel) {
        points.add((job.baseSalary * 1.19).roundToInt())
    }
    return points
}

/**
 * Vector salary trajectory sparkline rendered via `drawWithCache` (zero per-frame allocations).
 */
@Composable
fun SalarySparkline(
    job: Job,
    career: CareerState,
    countryCode: String,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val points = buildSalaryTrajectory(job, career)
    val maxLevel = CareerGraphService.maxLevelForCareer(career, job)
    val isTopRank = job.level >= maxLevel
    val currentFormatted = formatMoney(job.baseSalary, countryCode)
    val nextSalary = points.lastOrNull() ?: job.baseSalary
    val nextFormatted = formatMoney(nextSalary, countryCode)
    val nextBadgeText = if (isTopRank) {
        stringResource(R.string.career_sparkline_peak)
    } else {
        stringResource(R.string.career_sparkline_next_fmt, nextFormatted)
    }
    val cdText = stringResource(
        R.string.career_sparkline_cd_fmt,
        formatMoney(points.firstOrNull() ?: job.baseSalary, countryCode),
        nextFormatted
    )

    val lineColor = tokens.positive.accent
    val projectedColor = tokens.brand.accent
    val nodeSurface = tokens.surfaceElevated
    val isLargeScale = LocalDensity.current.fontScale >= 1.45f

    if (isLargeScale) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.surfaceSunken.copy(alpha = 0.65f))
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = cdText
                },
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.career_sparkline_header),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.inkSecondary
            )
            StatusPill(
                label = nextBadgeText,
                tone = if (isTopRank) Tone.WARM else Tone.POSITIVE
            )
            SalarySparklineCanvas(
                points = points,
                isTopRank = isTopRank,
                lineColor = lineColor,
                projectedColor = projectedColor,
                nodeSurface = nodeSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
            )
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.surfaceSunken.copy(alpha = 0.65f))
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = cdText
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.career_sparkline_header),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkSecondary
                )
                Spacer(modifier = Modifier.height(2.dp))
                StatusPill(
                    label = nextBadgeText,
                    tone = if (isTopRank) Tone.WARM else Tone.POSITIVE
                )
            }

            SalarySparklineCanvas(
                points = points,
                isTopRank = isTopRank,
                lineColor = lineColor,
                projectedColor = projectedColor,
                nodeSurface = nodeSurface,
                modifier = Modifier
                    .widthFractionOrFixed()
                    .height(34.dp)
            )
        }
    }
}

@Composable
private fun SalarySparklineCanvas(
    points: List<Int>,
    isTopRank: Boolean,
    lineColor: Color,
    projectedColor: Color,
    nodeSurface: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.drawWithCache {
                    val linePath = Path()
                    val fillPath = Path()
                    val count = points.size.coerceAtLeast(2)
                    val minVal = points.minOrNull()?.toFloat() ?: 0f
                    val maxVal = (points.maxOrNull()?.toFloat() ?: 1f).coerceAtLeast(minVal + 1f)
                    val padH = 6.dp.toPx()
                    val padV = 5.dp.toPx()
                    val usableW = (size.width - padH * 2f).coerceAtLeast(1f)
                    val usableH = (size.height - padV * 2f).coerceAtLeast(1f)

                    val coords = points.mapIndexed { idx, v ->
                        val x = padH + usableW * (idx.toFloat() / (count - 1).toFloat())
                        val norm = ((v.toFloat() - minVal) / (maxVal - minVal)).coerceIn(0f, 1f)
                        val y = padV + usableH * (1f - norm)
                        Offset(x, y)
                    }

                    linePath.reset()
                    fillPath.reset()
                    coords.forEachIndexed { idx, pt ->
                        if (idx == 0) {
                            linePath.moveTo(pt.x, pt.y)
                            fillPath.moveTo(pt.x, size.height - padV)
                            fillPath.lineTo(pt.x, pt.y)
                        } else {
                            linePath.lineTo(pt.x, pt.y)
                            fillPath.lineTo(pt.x, pt.y)
                        }
                    }
                    fillPath.lineTo(coords.last().x, size.height - padV)
                    fillPath.close()

                    val areaBrush = Brush.verticalGradient(
                        colors = listOf(
                            lineColor.copy(alpha = 0.28f),
                            lineColor.copy(alpha = 0.02f)
                        )
                    )
                    val strokeStyle = Stroke(
                        width = 2.2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )

                    onDrawBehind {
                        drawPath(path = fillPath, brush = areaBrush)
                        drawPath(path = linePath, color = lineColor, style = strokeStyle)
                        val currentIndex = if (!isTopRank && coords.size >= 2) coords.lastIndex - 1 else coords.lastIndex
                        val currentPt = coords[currentIndex]
                        drawCircle(
                            color = lineColor,
                            radius = 4.dp.toPx(),
                            center = currentPt
                        )
                        if (!isTopRank && coords.size >= 2) {
                            val projectedPt = coords.last()
                            drawCircle(
                                color = nodeSurface,
                                radius = 4.dp.toPx(),
                                center = projectedPt
                            )
                            drawCircle(
                                color = projectedColor,
                                radius = 4.dp.toPx(),
                                center = projectedPt,
                                style = Stroke(width = 1.8.dp.toPx())
                            )
                        }
                    }
                }
        )
}

private fun Modifier.widthFractionOrFixed(): Modifier = this.then(Modifier.fillMaxWidth(0.42f))
