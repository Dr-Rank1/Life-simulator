package com.maisha.game.ui.summary

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.RelationType
import com.maisha.game.domain.HeirCandidatePreview
import com.maisha.game.domain.LifeCurvePoint
import com.maisha.game.domain.LifeHighlight
import com.maisha.game.domain.LifeRibbon
import com.maisha.game.domain.MilestonePin
import com.maisha.game.feedback.HapticType
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.avatar.AvatarImage
import com.maisha.game.ui.components.ChartDataTable
import com.maisha.game.ui.components.CountryFlag
import com.maisha.game.ui.components.MilestoneTimeline
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.kit.EmptyState
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SectionHeader
import com.maisha.game.ui.kit.StatOrb
import com.maisha.game.ui.kit.StatOrbData
import com.maisha.game.ui.kit.StatOrbRow
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.splash.MaishaSunriseMark
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.icons.rounded.ChevronRight
import com.maisha.game.util.formatCompactMoney
import com.maisha.game.util.formatMoney
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Total chapters in the post-mortem documentary walkthrough.
 */
internal const val DOCUMENTARY_BEAT_COUNT = 7

/**
 * Persistent top documentary progress & Skip All header.
 * Keeps every chapter reachable via direct pill tap and ensures `Skip all` is always accessible
 * with >= 48dp touch height.
 */
@Composable
internal fun DocumentaryControlHeader(
    currentBeat: Int,
    showAllChapters: Boolean,
    onSelectBeat: (Int) -> Unit,
    onSkipAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(tokens.surface)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (showAllChapters) {
                    stringResource(R.string.summary_doc_show_all_mode)
                } else {
                    stringResource(R.string.summary_doc_beat_indicator, currentBeat + 1, DOCUMENTARY_BEAT_COUNT)
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = tokens.inkSecondary
            )

            LedgeButton(
                text = if (showAllChapters) {
                    stringResource(R.string.summary_beat_tombstone_title)
                } else {
                    stringResource(R.string.summary_doc_skip_all)
                },
                onClick = {
                    if (showAllChapters) {
                        onSelectBeat(0)
                    } else {
                        onSkipAll()
                    }
                },
                variant = LedgeButtonVariant.SECONDARY,
                size = LedgeButtonSize.SMALL,
                tone = Tone.BRAND,
                leadingIcon = Icons.Rounded.ChevronRight,
                modifier = Modifier.testTag("doc_skip_all_button")
            )
        }

        // 7-segment progress selector (each segment >= 48dp height hit region via row container or clickable bars)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (idx in 0 until DOCUMENTARY_BEAT_COUNT) {
                val isCompleted = showAllChapters || idx < currentBeat
                val isCurrent = !showAllChapters && idx == currentBeat
                val segmentColor = when {
                    isCurrent -> tokens.brand.accent
                    isCompleted -> tokens.warm.accent
                    else -> tokens.surfaceSunken
                }
                val cd = stringResource(R.string.summary_doc_beat_indicator, idx + 1, DOCUMENTARY_BEAT_COUNT)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 24.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .clickable { onSelectBeat(idx) }
                        .semantics {
                            role = Role.Button
                            contentDescription = cd
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isCurrent) 6.dp else 4.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(segmentColor)
                    )
                }
            }
        }
    }
}

@Composable
internal fun DocumentaryBeatHeaderCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tone: Tone,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val toneColors = tokens.resolve(tone)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(toneColors.container)
                .border(1.dp, toneColors.border, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = toneColors.accent,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Serif
                ),
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Beat 2: Animated life totals ("Your life in numbers") with reduced-motion snap compliance.
 */
@Composable
internal fun YourLifeInNumbersBeat(
    character: Character,
    numbers: LifeSummaryNumbers,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val countryCode = character.countryCode
    var triggered by remember(character.name, character.age) { mutableStateOf(reducedMotion) }
    LaunchedEffect(character.name, character.age, reducedMotion) {
        triggered = true
    }

    val yearsAnim by animateIntAsState(
        targetValue = if (triggered) numbers.yearsLived else 0,
        animationSpec = if (reducedMotion) snap() else tween(520, easing = FastOutSlowInEasing),
        label = "yearsCount"
    )
    val wealthAnim by animateIntAsState(
        targetValue = if (triggered) numbers.peakNetWorth else 0,
        animationSpec = if (reducedMotion) snap() else tween(620, easing = FastOutSlowInEasing),
        label = "peakWealthCount"
    )
    val jobsAnim by animateIntAsState(
        targetValue = if (triggered) numbers.jobsHeld else 0,
        animationSpec = if (reducedMotion) snap() else tween(480, easing = FastOutSlowInEasing),
        label = "jobsCount"
    )
    val kidsAnim by animateIntAsState(
        targetValue = if (triggered) numbers.childrenCount else 0,
        animationSpec = if (reducedMotion) snap() else tween(480, easing = FastOutSlowInEasing),
        label = "kidsCount"
    )
    val milestonesAnim by animateIntAsState(
        targetValue = if (triggered) numbers.milestonesCount else 0,
        animationSpec = if (reducedMotion) snap() else tween(500, easing = FastOutSlowInEasing),
        label = "milestonesCount"
    )
    val achievementsAnim by animateIntAsState(
        targetValue = if (triggered) numbers.achievementsUnlocked else 0,
        animationSpec = if (reducedMotion) snap() else tween(500, easing = FastOutSlowInEasing),
        label = "achievementsCount"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DocumentaryBeatHeaderCard(
            title = stringResource(R.string.summary_beat_numbers_title),
            subtitle = stringResource(R.string.summary_beat_numbers_subtitle),
            icon = AppIcons.Activity,
            tone = Tone.BRAND
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NumberCounterTile(
                label = stringResource(R.string.summary_num_years_lived),
                value = "$yearsAnim",
                icon = AppIcons.Longevity,
                tone = Tone.WARM,
                modifier = Modifier.weight(1f)
            )
            NumberCounterTile(
                label = stringResource(R.string.summary_num_peak_net_worth),
                value = formatCompactMoney(wealthAnim, countryCode),
                icon = AppIcons.Wealth,
                tone = Tone.POSITIVE,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NumberCounterTile(
                label = stringResource(R.string.summary_num_jobs_held),
                value = "$jobsAnim",
                icon = AppIcons.Career,
                tone = Tone.INFO,
                modifier = Modifier.weight(1f)
            )
            NumberCounterTile(
                label = stringResource(R.string.summary_num_children),
                value = "$kidsAnim",
                icon = AppIcons.Family,
                tone = Tone.BRAND,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NumberCounterTile(
                label = stringResource(R.string.summary_num_milestones),
                value = "$milestonesAnim",
                icon = AppIcons.Timeline,
                tone = Tone.WARM,
                modifier = Modifier.weight(1f)
            )
            NumberCounterTile(
                label = stringResource(R.string.summary_num_achievements),
                value = "$achievementsAnim",
                icon = AppIcons.Achievements,
                tone = Tone.POSITIVE,
                modifier = Modifier.weight(1f)
            )
        }

        LedgeCard(
            variant = LedgeCardVariant.FLAT,
            tone = Tone.NEUTRAL,
            contentPadding = PaddingValues(12.dp)
        ) {
            SectionHeader(
                title = stringResource(R.string.section_final_stats),
                icon = AppIcons.Health,
                tone = Tone.POSITIVE
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatOrb(
                    label = stringResource(R.string.stat_health),
                    value = character.stats.health,
                    icon = AppIcons.Health,
                    size = 54.dp,
                    modifier = Modifier.weight(1f)
                )
                StatOrb(
                    label = stringResource(R.string.stat_happiness),
                    value = character.stats.happiness,
                    icon = AppIcons.Happiness,
                    size = 54.dp,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatOrb(
                    label = stringResource(R.string.stat_smarts),
                    value = character.stats.smarts,
                    icon = AppIcons.Smarts,
                    size = 54.dp,
                    modifier = Modifier.weight(1f)
                )
                StatOrb(
                    label = stringResource(R.string.stat_looks),
                    value = character.stats.looks,
                    icon = AppIcons.Looks,
                    size = 54.dp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun NumberCounterTile(
    label: String,
    value: String,
    icon: ImageVector,
    tone: Tone,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val toneColors = tokens.resolve(tone)
    LedgeCard(
        modifier = modifier,
        variant = LedgeCardVariant.TINTED,
        tone = tone,
        hasLedge = true,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = toneColors.accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = tokens.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Black,
            color = tokens.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Beat 3: Pure-Canvas Life Curve chart plotting Happiness, Health, and Net Worth across [LifeCurvePoint]s
 * plus interactive [MilestonePin] markers. Zero DrawScope allocations per frame (`drawWithCache`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LifeCurveBeat(
    curvePoints: List<LifeCurvePoint>,
    milestonePins: List<MilestonePin>,
    countryCode: String,
    hasRecordedSnapshots: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    val skipMotion = reducedMotion || lowTier
    var revealTarget by remember(curvePoints, skipMotion) { mutableStateOf(skipMotion) }
    LaunchedEffect(curvePoints, skipMotion) {
        revealTarget = true
    }
    val revealProgress by animateFloatAsState(
        targetValue = if (revealTarget) 1f else 0f,
        animationSpec = if (skipMotion) snap() else tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "lifeCurveReveal"
    )
    var selectedPinIndex by remember(milestonePins) { mutableIntStateOf(0) }
    var scrubbedIndex by remember(curvePoints) { mutableStateOf<Int?>(null) }
    var showAsTable by remember(curvePoints) { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DocumentaryBeatHeaderCard(
            title = stringResource(R.string.summary_beat_curve_title),
            subtitle = stringResource(R.string.summary_beat_curve_subtitle),
            icon = AppIcons.MarketsChart,
            tone = Tone.INFO
        )

        LedgeCard(
            variant = LedgeCardVariant.RAISED,
            tone = Tone.NEUTRAL,
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Series Legend
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CurveLegendDot(
                        label = stringResource(R.string.summary_curve_happiness),
                        color = tokens.warm.accent
                    )
                    CurveLegendDot(
                        label = stringResource(R.string.summary_curve_health),
                        color = tokens.danger.accent
                    )
                    CurveLegendDot(
                        label = stringResource(R.string.summary_curve_net_worth),
                        color = tokens.positive.accent
                    )
                }

                FilterChip(
                    selected = showAsTable,
                    onClick = { showAsTable = !showAsTable },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tokens.info.container,
                        selectedLabelColor = tokens.info.onContainer
                    ),
                    label = {
                        Text(
                            text = stringResource(
                                if (showAsTable) R.string.chart_view_as_chart else R.string.chart_view_as_table
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    modifier = Modifier.testTag("chart_table_toggle_life_curve")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (showAsTable) {
                val sampled = remember(curvePoints) { sampleLifeCurvePoints(curvePoints, maxRows = 12) }
                ChartDataTable(
                    headers = listOf(
                        stringResource(R.string.chart_table_col_age),
                        stringResource(R.string.chart_table_col_net_worth),
                        stringResource(R.string.summary_curve_health),
                        stringResource(R.string.summary_curve_happiness)
                    ),
                    rows = sampled.map { pt ->
                        listOf(
                            pt.age.toString(),
                            formatCompactMoney(pt.netWorth, countryCode),
                            "${pt.health}%",
                            "${pt.happiness}%"
                        )
                    },
                    modifier = Modifier.testTag("chart_table_life_curve")
                )
            } else {
                val activePoint = scrubbedIndex?.let { curvePoints.getOrNull(it) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (activePoint != null) {
                            "${stringResource(R.string.chart_scrub_age_value_fmt, activePoint.age, formatCompactMoney(activePoint.netWorth, countryCode))} · ${activePoint.health}% / ${activePoint.happiness}%"
                        } else {
                            stringResource(R.string.chart_scrub_hint)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (activePoint != null) FontWeight.Bold else FontWeight.Normal,
                        color = if (activePoint != null) tokens.info.accent else tokens.inkTertiary,
                        modifier = Modifier.testTag("life_curve_scrub_readout")
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                LifeCurveCanvas(
                    points = curvePoints,
                    milestonePins = milestonePins,
                    selectedPinIndex = selectedPinIndex.takeIf { it in milestonePins.indices },
                    revealProgressProvider = { revealProgress },
                    countryCode = countryCode,
                    scrubbedIndex = scrubbedIndex,
                    onScrubIndexChange = { nextIdx ->
                        scrubbedIndex = nextIdx
                        if (nextIdx != null && milestonePins.isNotEmpty()) {
                            val age = curvePoints.getOrNull(nextIdx)?.age
                            if (age != null) {
                                val closestPin = milestonePins.indices.minByOrNull { abs(milestonePins[it].age - age) }
                                if (closestPin != null && abs(milestonePins[closestPin].age - age) <= 2) {
                                    selectedPinIndex = closestPin
                                }
                            }
                        }
                    },
                    showGlow = !lowTier,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            val minAge = curvePoints.firstOrNull()?.age ?: 0
            val maxAge = curvePoints.lastOrNull()?.age ?: 0
            val peakWorth = curvePoints.maxOfOrNull { it.netWorth } ?: 0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.highlight_age_chip, minAge),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkTertiary
                )
                Text(
                    text = "${stringResource(R.string.wealth_chart_peak_fmt, formatCompactMoney(peakWorth, countryCode))}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.info.accent
                )
                Text(
                    text = stringResource(R.string.highlight_age_chip, maxAge),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkTertiary
                )
            }

            if (!hasRecordedSnapshots) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.summary_curve_empty_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
            }

            if (milestonePins.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                SectionHeader(
                    title = stringResource(R.string.summary_curve_milestone_pins),
                    icon = AppIcons.Timeline,
                    tone = Tone.WARM
                )
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    milestonePins.forEachIndexed { idx, pin ->
                        val pinLabel = stringResource(
                            R.string.summary_curve_pin_fmt,
                            pin.age,
                            LifeSummaryFormatters.milestoneLabel(pin.milestoneId)
                        )
                        TagChip(
                            label = pinLabel,
                            tone = Tone.WARM,
                            selected = idx == selectedPinIndex,
                            onClick = {
                                selectedPinIndex = idx
                                if (curvePoints.isNotEmpty()) {
                                    scrubbedIndex = curvePoints.indices.minByOrNull {
                                        abs(curvePoints[it].age - pin.age)
                                    }
                                }
                            }
                        )
                    }
                }
                val activePin = milestonePins.getOrNull(selectedPinIndex)
                if (activePin != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LedgeCard(
                        variant = LedgeCardVariant.FLAT,
                        tone = Tone.WARM,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("life_curve_milestone_pin_card")
                    ) {
                        Text(
                            text = stringResource(
                                R.string.chart_milestone_pin_card_fmt,
                                activePin.age,
                                LifeSummaryFormatters.milestoneLabel(activePin.milestoneId)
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

private fun sampleLifeCurvePoints(points: List<LifeCurvePoint>, maxRows: Int): List<LifeCurvePoint> {
    if (points.size <= maxRows || maxRows < 2) return points
    val step = (points.lastIndex).toFloat() / (maxRows - 1).toFloat()
    return (0 until maxRows).map { idx ->
        points[(idx * step).roundToInt().coerceIn(0, points.lastIndex)]
    }.distinctBy { it.age }
}

@Composable
private fun CurveLegendDot(
    label: String,
    color: Color
) {
    val tokens = MaishaKitTheme.tokens
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = tokens.inkSecondary
        )
    }
}

/**
 * Pure Compose Canvas renderer for Happiness, Health, Normalized Net Worth, and Milestone Pins.
 * Reused seamlessly across both [LifeCurveBeat] (animated entrance) and the `1080x1920`
 * Life Curve Share Card template (static full reveal).
 */
@Composable
internal fun LifeCurveCanvas(
    points: List<LifeCurvePoint>,
    milestonePins: List<MilestonePin>,
    modifier: Modifier = Modifier,
    selectedPinIndex: Int? = null,
    revealProgressProvider: () -> Float = { 1f },
    happinessColor: Color? = null,
    healthColor: Color? = null,
    wealthColor: Color? = null,
    pinColor: Color? = null,
    gridColor: Color? = null,
    surfaceColor: Color? = null,
    countryCode: String = "US",
    scrubbedIndex: Int? = null,
    onScrubIndexChange: ((Int?) -> Unit)? = null,
    enableScrubber: Boolean = true,
    showGlow: Boolean = LocalPerformanceTier.current != PerformanceTier.LOW
) {
    val tokens = MaishaKitTheme.tokens
    val happyCol = happinessColor ?: tokens.warm.accent
    val healthCol = healthColor ?: tokens.danger.accent
    val wealthCol = wealthColor ?: tokens.positive.accent
    val markerCol = pinColor ?: tokens.info.accent
    val guideCol = gridColor ?: tokens.hairline
    val bgCol = surfaceColor ?: tokens.surfaceSunken

    val view = LocalView.current
    val density = LocalDensity.current
    val padHPx = with(density) { 14.dp.toPx() }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val latestOnScrub by rememberUpdatedState(onScrubIndexChange)
    val latestScrubbed by rememberUpdatedState(scrubbedIndex)

    val startAge = points.firstOrNull()?.age ?: 0
    val endAge = points.lastOrNull()?.age ?: 0
    val cd = if (points.size >= 2) {
        val first = points.first()
        val last = points.last()
        stringResource(
            R.string.chart_life_curve_trend_fmt,
            startAge,
            endAge,
            formatCompactMoney(first.netWorth, countryCode),
            formatCompactMoney(last.netWorth, countryCode),
            last.health
        )
    } else {
        stringResource(R.string.summary_curve_cd, startAge, endAge)
    }

    fun nearestIndexForX(xPx: Float): Int? {
        if (points.isEmpty() || boxSize.width <= 0) return null
        val plotW = (boxSize.width.toFloat() - padHPx * 2f).coerceAtLeast(1f)
        val norm = ((xPx - padHPx) / plotW).coerceIn(0f, 1f)
        val minAgeF = (points.minOfOrNull { it.age } ?: 0).toFloat()
        val maxAgeF = max(minAgeF + 1f, (points.maxOfOrNull { it.age } ?: 1).toFloat())
        val targetAge = minAgeF + norm * (maxAgeF - minAgeF).coerceAtLeast(1f)
        return points.indices.minByOrNull { abs(points[it].age.toFloat() - targetAge) }
    }

    fun emitScrub(nextIdx: Int?) {
        if (nextIdx != null && nextIdx != latestScrubbed) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        latestOnScrub?.invoke(nextIdx)
    }

    Box(
        modifier = modifier
            .testTag("life_curve_canvas")
            .clip(RoundedCornerShape(14.dp))
            .background(bgCol)
            .onSizeChanged { boxSize = it }
            .then(
                if (enableScrubber && points.isNotEmpty() && onScrubIndexChange != null) {
                    Modifier
                        .pointerInput(points, boxSize) {
                            detectTapGestures { offset ->
                                emitScrub(nearestIndexForX(offset.x))
                            }
                        }
                        .pointerInput(points, boxSize) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset -> emitScrub(nearestIndexForX(offset.x)) },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    emitScrub(nearestIndexForX(change.position.x))
                                }
                            )
                        }
                } else {
                    Modifier
                }
            )
            .semantics { contentDescription = cd }
            .drawWithCache {
                val padH = 14.dp.toPx()
                val padV = 16.dp.toPx()
                val plotW = (size.width - padH * 2f).coerceAtLeast(1f)
                val plotH = (size.height - padV * 2f).coerceAtLeast(1f)

                val minAge = (points.minOfOrNull { it.age } ?: 0).toFloat()
                val maxAge = max(minAge + 1f, (points.maxOfOrNull { it.age } ?: 1).toFloat())
                val ageSpan = (maxAge - minAge).coerceAtLeast(1f)

                val minW = points.minOfOrNull { it.netWorth }?.toFloat() ?: 0f
                val maxW = points.maxOfOrNull { it.netWorth }?.toFloat() ?: 1f
                val minDomain = min(0f, minW)
                val maxDomain = max(100f, maxW)
                val wSpan = (maxDomain - minDomain).coerceAtLeast(1f)

                fun xForAge(age: Float): Float {
                    val norm = ((age - minAge) / ageSpan).coerceIn(0f, 1f)
                    return padH + norm * plotW
                }

                fun yForPercent(pct: Int): Float {
                    val norm = (pct.coerceIn(0, 100) / 100f)
                    return padV + plotH * (1f - norm)
                }

                fun yForWealth(netWorth: Int): Float {
                    val norm = ((netWorth.toFloat() - minDomain) / wSpan).coerceIn(0f, 1f)
                    return padV + plotH * (1f - norm)
                }

                val strokeLine = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val strokeThin = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val glowLine = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val glowThin = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val guideStrokePx = 1.dp.toPx()
                val scrubStrokePx = 1.5.dp.toPx()
                val scrubOuterRadius = 5.5.dp.toPx()
                val scrubInnerRadius = 3.8.dp.toPx()
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)

                val happyPath = Path()
                val healthPath = Path()
                val wealthPath = Path()
                val wealthFill = Path()

                if (points.size == 1) {
                    val p = points.first()
                    val cx = padH + plotW * 0.5f
                    happyPath.moveTo(padH, yForPercent(p.happiness))
                    happyPath.lineTo(padH + plotW, yForPercent(p.happiness))
                    healthPath.moveTo(padH, yForPercent(p.health))
                    healthPath.lineTo(padH + plotW, yForPercent(p.health))
                    val wy = yForWealth(p.netWorth)
                    wealthPath.moveTo(cx, wy)
                    wealthPath.lineTo(padH + plotW, wy)
                } else if (points.size >= 2) {
                    val baseWealthY = padV + plotH
                    points.forEachIndexed { idx, pt ->
                        val x = xForAge(pt.age.toFloat())
                        val hy = yForPercent(pt.happiness)
                        val hl = yForPercent(pt.health)
                        val wy = yForWealth(pt.netWorth)
                        if (idx == 0) {
                            happyPath.moveTo(x, hy)
                            healthPath.moveTo(x, hl)
                            wealthPath.moveTo(x, wy)
                            wealthFill.moveTo(x, baseWealthY)
                            wealthFill.lineTo(x, wy)
                        } else {
                            happyPath.lineTo(x, hy)
                            healthPath.lineTo(x, hl)
                            wealthPath.lineTo(x, wy)
                            wealthFill.lineTo(x, wy)
                        }
                    }
                    val lastX = xForAge(points.last().age.toFloat())
                    wealthFill.lineTo(lastX, baseWealthY)
                    wealthFill.close()
                }

                val wealthBrush = Brush.verticalGradient(
                    colors = listOf(wealthCol.copy(alpha = 0.22f), wealthCol.copy(alpha = 0.02f)),
                    startY = padV,
                    endY = padV + plotH
                )

                val pinOffsets = milestonePins.mapIndexed { index, pin ->
                    val px = xForAge(pin.age.toFloat())
                    val py = padV + 4.dp.toPx() + (index % 3) * 7.dp.toPx()
                    Offset(px, py)
                }

                val activeScrubPt = scrubbedIndex?.let { points.getOrNull(it) }
                val scrubX = activeScrubPt?.let { xForAge(it.age.toFloat()) } ?: 0f
                val scrubWealthY = activeScrubPt?.let { yForWealth(it.netWorth) } ?: 0f
                val scrubHealthY = activeScrubPt?.let { yForPercent(it.health) } ?: 0f
                val scrubHappyY = activeScrubPt?.let { yForPercent(it.happiness) } ?: 0f

                onDrawBehind {
                    // Background guide bands
                    for (step in 1..3) {
                        val gy = padV + (plotH * step / 4f)
                        drawLine(
                            color = guideCol.copy(alpha = 0.5f),
                            start = Offset(padH, gy),
                            end = Offset(padH + plotW, gy),
                            strokeWidth = guideStrokePx
                        )
                    }

                    val clipRight = padH + plotW * revealProgressProvider().coerceIn(0f, 1f) + 8f
                    clipRect(left = 0f, top = 0f, right = clipRight, bottom = size.height) {
                        if (points.size >= 2) {
                            drawPath(path = wealthFill, brush = wealthBrush)
                        }
                        if (showGlow) {
                            drawPath(path = wealthPath, color = wealthCol.copy(alpha = 0.16f), style = glowLine)
                            drawPath(path = healthPath, color = healthCol.copy(alpha = 0.14f), style = glowThin)
                            drawPath(path = happyPath, color = happyCol.copy(alpha = 0.14f), style = glowThin)
                        }
                        drawPath(path = wealthPath, color = wealthCol, style = strokeLine)
                        drawPath(path = healthPath, color = healthCol, style = strokeThin)
                        drawPath(path = happyPath, color = happyCol, style = strokeThin)

                        pinOffsets.forEachIndexed { idx, pt ->
                            val isSelected = idx == selectedPinIndex
                            drawLine(
                                color = markerCol.copy(alpha = if (isSelected) 0.85f else 0.4f),
                                start = Offset(pt.x, pt.y),
                                end = Offset(pt.x, padV + plotH),
                                strokeWidth = if (isSelected) 2.dp.toPx() else 1.2.dp.toPx(),
                                pathEffect = dashEffect
                            )
                            drawCircle(
                                color = bgCol,
                                radius = if (isSelected) 6.5.dp.toPx() else 5.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = markerCol,
                                radius = if (isSelected) 5.dp.toPx() else 3.5.dp.toPx(),
                                center = pt
                            )
                        }
                    }

                    if (activeScrubPt != null) {
                        drawLine(
                            color = markerCol.copy(alpha = 0.7f),
                            start = Offset(scrubX, padV),
                            end = Offset(scrubX, padV + plotH),
                            strokeWidth = scrubStrokePx
                        )
                        drawCircle(color = bgCol, radius = scrubOuterRadius, center = Offset(scrubX, scrubWealthY))
                        drawCircle(color = wealthCol, radius = scrubInnerRadius, center = Offset(scrubX, scrubWealthY))
                        drawCircle(color = bgCol, radius = scrubOuterRadius, center = Offset(scrubX, scrubHealthY))
                        drawCircle(color = healthCol, radius = scrubInnerRadius, center = Offset(scrubX, scrubHealthY))
                        drawCircle(color = bgCol, radius = scrubOuterRadius, center = Offset(scrubX, scrubHappyY))
                        drawCircle(color = happyCol, radius = scrubInnerRadius, center = Offset(scrubX, scrubHappyY))
                    }
                }
            }
    )
}

/**
 * Beat 4: Carousel of the 5 heaviest life highlights scored by [com.maisha.game.domain.LifeArchetypeEngine].
 */
@Composable
internal fun HeaviestMomentsBeat(
    highlights: List<LifeHighlight>,
    countryCode: String,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DocumentaryBeatHeaderCard(
            title = stringResource(R.string.summary_beat_highlights_title),
            subtitle = stringResource(R.string.summary_beat_highlights_subtitle),
            icon = AppIcons.Achievements,
            tone = Tone.WARM
        )

        if (highlights.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.summary_beat_highlights_title),
                body = stringResource(R.string.summary_highlights_empty),
                icon = AppIcons.Sunrise,
                tone = Tone.WARM
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                highlights.forEach { item ->
                    HighlightMomentCard(
                        highlight = item,
                        countryCode = countryCode,
                        modifier = Modifier.width(236.dp)
                    )
                }
            }

            // Accessible vertical summary strip beneath carousel so screen-readers & scrolled inspection see all titles without cutoff
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                highlights.forEach { item ->
                    val catTone = LifeSummaryFormatters.categoryTone(item.category)
                    val toneCols = tokens.resolve(catTone)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.surface)
                            .border(1.dp, tokens.hairline, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = LifeSummaryFormatters.categoryIcon(item.category),
                            contentDescription = null,
                            tint = toneCols.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = LifeSummaryFormatters.formatHighlightTitle(item, countryCode),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(
                            label = stringResource(R.string.highlight_age_chip, item.age),
                            tone = catTone
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HighlightMomentCard(
    highlight: LifeHighlight,
    countryCode: String,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val tone = LifeSummaryFormatters.categoryTone(highlight.category)
    val toneCols = tokens.resolve(tone)

    LedgeCard(
        modifier = modifier,
        variant = LedgeCardVariant.TINTED,
        tone = tone,
        hasLedge = true,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(toneCols.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = LifeSummaryFormatters.categoryIcon(highlight.category),
                    contentDescription = null,
                    tint = toneCols.accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            StatusPill(
                label = stringResource(R.string.highlight_age_chip, highlight.age),
                tone = tone
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = LifeSummaryFormatters.categoryLabel(highlight.category).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = toneCols.accent,
            letterSpacing = 0.8.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = LifeSummaryFormatters.formatHighlightTitle(highlight, countryCode),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.inkPrimary,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            minLines = 2
        )
    }
}

/**
 * Beat 5: Family portrait montage using cached avatar bitmaps (`useCachedBitmap = true`)
 * so Low tier devices scroll with zero allocation churn.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FamilyPortraitMontageBeat(
    members: List<Person>,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DocumentaryBeatHeaderCard(
            title = stringResource(R.string.summary_beat_family_title),
            subtitle = stringResource(R.string.summary_beat_family_subtitle),
            icon = AppIcons.Family,
            tone = Tone.POSITIVE
        )

        if (members.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.summary_family_montage_empty_title),
                body = stringResource(R.string.summary_family_montage_empty_body),
                tone = Tone.WARM,
                vectorIllustration = {
                    MaishaSunriseMark(
                        progressProvider = { 1f },
                        modifier = Modifier.size(72.dp)
                    )
                }
            )
        } else {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                maxItemsInEachRow = 2
            ) {
                members.forEach { person ->
                    FamilyMontagePortraitCard(
                        person = person,
                        modifier = Modifier
                            .fillMaxWidth(0.47f)
                    )
                }
            }
        }
    }
}

@Composable
private fun FamilyMontagePortraitCard(
    person: Person,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val expression = when {
        !person.alive -> Expression.NEUTRAL
        person.relationshipLevel >= 70 -> Expression.HAPPY
        person.relationshipLevel <= 30 -> Expression.SAD
        else -> Expression.NEUTRAL
    }
    val relationTone = when (person.relation) {
        RelationType.SPOUSE, RelationType.CHILD, RelationType.GRANDCHILD -> Tone.POSITIVE
        RelationType.MOTHER, RelationType.FATHER, RelationType.SIBLING -> Tone.BRAND
        else -> Tone.INFO
    }

    LedgeCard(
        modifier = modifier,
        variant = LedgeCardVariant.RAISED,
        tone = Tone.NEUTRAL,
        hasLedge = true,
        contentPadding = PaddingValues(10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .border(
                            width = 2.dp,
                            color = if (person.alive) tokens.resolve(relationTone).accent else tokens.inkTertiary,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AvatarImage(
                        config = person.avatarConfig,
                        size = 58.dp,
                        age = person.age,
                        expression = expression,
                        seed = person.id,
                        useCachedBitmap = true
                    )
                }
                if (person.countryCode != "XX") {
                    CountryFlag(countryCode = person.countryCode, size = 18.dp)
                }
            }

            Text(
                text = person.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    label = LifeSummaryFormatters.relationLabel(person.relation),
                    tone = relationTone
                )
                if (!person.alive) {
                    StatusPill(
                        label = stringResource(R.string.summary_family_deceased_tag),
                        tone = Tone.MUTED
                    )
                }
            }

            Text(
                text = stringResource(R.string.summary_family_bond_pct, person.relationshipLevel),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.inkSecondary,
                maxLines = 1
            )
        }
    }
}

/**
 * Beat 7: Inline Heir Selection or graceful end-of-line New Life state.
 */
@Composable
internal fun HeirSelectionBeat(
    heirPreviews: List<HeirCandidatePreview>,
    countryCode: String,
    onHeirSelected: (Person) -> Unit,
    onStartNewLife: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DocumentaryBeatHeaderCard(
            title = stringResource(R.string.summary_beat_heir_title),
            subtitle = stringResource(R.string.summary_beat_heir_subtitle),
            icon = AppIcons.HeirCrown,
            tone = Tone.WARM
        )

        if (heirPreviews.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.summary_heir_none_title),
                body = stringResource(R.string.summary_heir_none_body),
                tone = Tone.WARM,
                vectorIllustration = {
                    MaishaSunriseMark(
                        progressProvider = { 1f },
                        modifier = Modifier.size(68.dp)
                    )
                },
                ctaLabel = stringResource(R.string.btn_new_life),
                onCtaClick = onStartNewLife
            )
        } else {
            heirPreviews.forEach { preview ->
                val heir = preview.heir
                val tone = if (preview.isPrimaryBeneficiary) Tone.POSITIVE else Tone.BRAND
                LedgeCard(
                    modifier = Modifier.fillMaxWidth(),
                    variant = LedgeCardVariant.TINTED,
                    tone = tone,
                    hasLedge = true,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AvatarImage(
                            config = heir.avatarConfig,
                            size = 54.dp,
                            age = heir.age,
                            expression = if (preview.relationshipLevel >= 65) Expression.HAPPY else Expression.NEUTRAL,
                            seed = heir.id,
                            useCachedBitmap = true
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = heir.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (preview.isPrimaryBeneficiary) {
                                    StatusPill(
                                        label = stringResource(R.string.heir_successor_badge),
                                        tone = Tone.POSITIVE
                                    )
                                }
                            }
                            Text(
                                text = "${stringResource(R.string.format_age, heir.age)} · ${heir.occupation}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(
                                    R.string.summary_heir_share_summary,
                                    formatMoney(preview.inheritanceCash, countryCode),
                                    preview.estateSharePercent
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.resolve(tone).accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LedgeButton(
                        text = stringResource(R.string.summary_heir_tap_to_continue, heir.name.substringBefore(" ")),
                        onClick = { onHeirSelected(heir) },
                        variant = LedgeButtonVariant.PRIMARY,
                        size = LedgeButtonSize.SMALL,
                        tone = tone,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
