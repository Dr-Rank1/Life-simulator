package com.maisha.game.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.model.Character
import com.maisha.game.ui.kit.DeltaChip
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SectionHeader
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.StatOrb
import com.maisha.game.ui.kit.StatSparkline
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.statConditionLabel
import com.maisha.game.ui.kit.statThresholdTone
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaContext
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaSurface
import com.maisha.game.ui.theme.Tone
import kotlin.math.roundToInt
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

private val DRIVER_PAREN_DELTA_REGEX = Regex("""\(([+\-]?\d+[^)]+)\)""")
private val DRIVER_SPLIT_REGEX = Regex(""",\s*(?=[+\-])""")

@Immutable
data class StatDriverEntry(
    val age: Int,
    val summary: String,
    val deltaToken: String,
    val isPositive: Boolean
)

@Immutable
data class StatHistoryData(
    val statType: StatType,
    val currentValue: Int,
    val previousYearDelta: Int,
    val invertPolarity: Boolean,
    val sparklineValues: ImmutableList<Float>,
    val yearSpan: Int,
    val recentDrivers: ImmutableList<StatDriverEntry>
)

/**
 * Resolves up to 30 years of [com.maisha.game.data.model.YearSnapshot] points, year-over-year
 * trend delta, and up to 3 recent log drivers (when reliably parseable) for [statType].
 */
fun buildStatHistoryData(
    character: Character,
    statType: StatType,
    activeEnergy: Int? = null,
    activeStress: Int? = null
): StatHistoryData {
    val invert = statType == StatType.STRESS
    val currentValue = when (statType) {
        StatType.HEALTH -> character.stats.health
        StatType.HAPPINESS -> character.stats.happiness
        StatType.SMARTS -> character.stats.smarts
        StatType.LOOKS -> character.stats.looks
        StatType.KARMA -> character.stats.karma
        StatType.ENERGY -> activeEnergy ?: character.career.energyLevel
        StatType.STRESS -> activeStress ?: character.career.stress.roundToInt()
        else -> character.stats.health
    }.coerceIn(0, 100)

    val sortedSnapshots = character.yearSnapshots
        .sortedBy { it.age }
        .takeLast(30)

    fun snapshotMetric(s: com.maisha.game.data.model.YearSnapshot): Int? = when (statType) {
        StatType.HEALTH -> s.health
        StatType.HAPPINESS -> s.happiness
        StatType.SMARTS -> s.smarts
        else -> null
    }

    val prevSnap = sortedSnapshots.lastOrNull { it.age < character.age }
    val prevVal = prevSnap?.let(::snapshotMetric)
    val previousYearDelta = if (prevVal != null) currentValue - prevVal else 0

    val sparkValues = buildList {
        for (snap in sortedSnapshots) {
            snapshotMetric(snap)?.let { add(it.coerceIn(0, 100).toFloat()) }
        }
        val lastAge = sortedSnapshots.lastOrNull()?.age
        if (isEmpty() || (lastAge != null && lastAge < character.age)) {
            add(currentValue.toFloat())
        }
    }.takeLast(30).toImmutableList()

    val yearSpan = sparkValues.size.coerceAtLeast(1)
    val drivers = extractRecentStatDrivers(
        eventLog = character.eventLog,
        statType = statType,
        currentAge = character.age,
        invertPolarity = invert
    )

    return StatHistoryData(
        statType = statType,
        currentValue = currentValue,
        previousYearDelta = previousYearDelta,
        invertPolarity = invert,
        sparklineValues = sparkValues,
        yearSpan = yearSpan,
        recentDrivers = drivers
    )
}

/**
 * Computes the year-over-year delta against the most recent prior [YearSnapshot] for hero orbs.
 */
fun previousYearDeltaFor(
    character: Character,
    statType: StatType,
    currentValue: Int
): Int {
    val prev = character.yearSnapshots
        .filter { it.age < character.age }
        .maxByOrNull { it.age }
        ?: return 0
    val prevMetric = when (statType) {
        StatType.HEALTH -> prev.health
        StatType.HAPPINESS -> prev.happiness
        StatType.SMARTS -> prev.smarts
        else -> return 0
    }
    return currentValue.coerceIn(0, 100) - prevMetric.coerceIn(0, 100)
}

private fun extractRecentStatDrivers(
    eventLog: List<String>,
    statType: StatType,
    currentAge: Int,
    invertPolarity: Boolean
): ImmutableList<StatDriverEntry> {
    val matchTokens = when (statType) {
        StatType.HEALTH -> listOf("health")
        StatType.HAPPINESS -> listOf("happiness", "happy")
        StatType.SMARTS -> listOf("smarts", "smart")
        StatType.LOOKS -> listOf("looks", "look")
        StatType.KARMA -> listOf("karma")
        StatType.ENERGY -> listOf("energy")
        StatType.STRESS -> listOf("stress")
        else -> return persistentListOf()
    }

    var trackedAge = currentAge
    val agedEntries = ArrayList<Pair<Int, String>>(eventLog.size)
    for (raw in eventLog) {
        val trimmed = raw.trim()
        if (trimmed.startsWith("── Age ") ||
            (trimmed.startsWith("Age ") && trimmed.length <= 10 && trimmed.any { it.isDigit() })
        ) {
            trackedAge = trimmed.filter { it.isDigit() }.toIntOrNull() ?: trackedAge
        } else if (trimmed.isNotEmpty() && !trimmed.startsWith("::DEATH:")) {
            agedEntries.add(trackedAge to trimmed)
        }
    }

    val results = ArrayList<StatDriverEntry>(3)
    for (i in agedEntries.indices.reversed()) {
        if (results.size >= 3) break
        val (age, line) = agedEntries[i]
        val deltaBlock = DRIVER_PAREN_DELTA_REGEX.find(line)?.groups?.get(1)?.value ?: continue
        val parts = deltaBlock.split(DRIVER_SPLIT_REGEX)
        val matched = parts.firstOrNull { part ->
            val lower = part.lowercase()
            matchTokens.any { token -> lower.contains(token) }
        }?.trim() ?: continue

        val isNeg = matched.startsWith("-")
        val isPositive = if (isNeg) invertPolarity else !invertPolarity
        val cleanText = line.replace("($deltaBlock)", "").trim().trimEnd(',', ';')
        if (cleanText.isNotEmpty()) {
            results.add(
                StatDriverEntry(
                    age = age,
                    summary = cleanText,
                    deltaToken = matched,
                    isPositive = isPositive
                )
            )
        }
    }
    return results.toImmutableList()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatHistorySheet(
    character: Character,
    statType: StatType,
    activeEnergy: Int? = null,
    activeStress: Int? = null,
    onOpenDossier: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val history = remember(character, statType, activeEnergy, activeStress) {
        buildStatHistoryData(character, statType, activeEnergy, activeStress)
    }
    val statLabel = statDisplayTitle(statType)
    val statIcon = AppIcons.forStat(statType)
    val resolvedTone = statThresholdTone(history.currentValue, history.invertPolarity)
    val conditionLabel = statConditionLabel(history.currentValue, history.invertPolarity, resolvedTone)

    val context = when (statType) {
        StatType.HEALTH -> MaishaContext.HEALTH
        StatType.SMARTS -> MaishaContext.EDUCATION
        StatType.STRESS -> if (character.criminalRecord.currentlyIncarcerated) MaishaContext.PRISON else MaishaContext.CAREER
        StatType.LOOKS -> MaishaContext.FAME
        StatType.HAPPINESS -> MaishaContext.FAMILY
        else -> MaishaContext.LEGACY
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    SheetScaffold(
        title = stringResource(R.string.stat_history_title_fmt, statLabel),
        subtitle = stringResource(R.string.stat_history_subtitle_fmt, history.yearSpan, history.currentValue),
        leadingIcon = statIcon,
        tone = resolvedTone,
        context = context,
        sheetState = sheetState,
        onDismiss = onDismiss
    ) {
        LedgeCard(
            variant = LedgeCardVariant.RAISED,
            tone = resolvedTone,
            surfaceRecipe = MaishaSurface.PAPER,
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatOrb(
                    label = statLabel,
                    value = history.currentValue,
                    icon = statIcon,
                    previousYearDelta = history.previousYearDelta,
                    invertPolarity = history.invertPolarity,
                    size = 72.dp,
                    animateWave = false
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        label = conditionLabel,
                        tone = resolvedTone
                    )
                    val trendText = when {
                        history.previousYearDelta > 0 ->
                            stringResource(R.string.stat_history_trend_up_fmt, history.previousYearDelta)
                        history.previousYearDelta < 0 ->
                            stringResource(R.string.stat_history_trend_down_fmt, history.previousYearDelta)
                        else -> stringResource(R.string.stat_history_trend_steady)
                    }
                    val trendTone = when {
                        history.previousYearDelta == 0 -> Tone.NEUTRAL
                        (!history.invertPolarity && history.previousYearDelta > 0) ||
                            (history.invertPolarity && history.previousYearDelta < 0) -> Tone.POSITIVE
                        else -> Tone.DANGER
                    }
                    Text(
                        text = trendText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.resolve(trendTone).accent
                    )
                }
            }
        }

        // 30-year YearSnapshot sparkline
        LedgeCard(
            variant = LedgeCardVariant.SUNKEN,
            tone = Tone.NEUTRAL,
            hasLedge = false,
            contentPadding = PaddingValues(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.stat_history_snapshot_window_fmt, history.yearSpan),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkSecondary
                )
                val firstVal = history.sparklineValues.firstOrNull()?.roundToInt() ?: history.currentValue
                val lastVal = history.sparklineValues.lastOrNull()?.roundToInt() ?: history.currentValue
                StatSparkline(
                    values = history.sparklineValues,
                    tone = resolvedTone,
                    height = 76.dp,
                    contentDescriptionText = stringResource(
                        R.string.stat_history_sparkline_desc_fmt,
                        statLabel,
                        history.yearSpan,
                        firstVal,
                        lastVal
                    )
                )
            }
        }

        // Show recent drivers only when derived reliably from existing log deltas
        if (history.recentDrivers.isNotEmpty()) {
            SectionHeader(
                title = stringResource(R.string.stat_history_recent_drivers),
                icon = AppIcons.Timeline
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                history.recentDrivers.forEach { driver ->
                    LedgeCard(
                        variant = LedgeCardVariant.FLAT,
                        tone = if (driver.isPositive) Tone.POSITIVE else Tone.DANGER,
                        hasLedge = false,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                label = stringResource(R.string.stat_history_age_fmt, driver.age),
                                tone = Tone.NEUTRAL
                            )
                            Text(
                                text = driver.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.inkPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            DeltaChip(
                                delta = if (driver.isPositive) 1 else -1,
                                formattedDelta = driver.deltaToken
                            )
                        }
                    }
                }
            }
        }

        LedgeButton(
            text = stringResource(R.string.stat_history_view_dossier),
            onClick = {
                onDismiss()
                onOpenDossier()
            },
            variant = LedgeButtonVariant.SECONDARY,
            size = LedgeButtonSize.MEDIUM,
            fillMaxWidth = true
        )
    }
}

@Composable
private fun statDisplayTitle(type: StatType): String = when (type) {
    StatType.HEALTH -> stringResource(R.string.stat_health)
    StatType.HAPPINESS -> stringResource(R.string.stat_happiness)
    StatType.SMARTS -> stringResource(R.string.stat_smarts)
    StatType.LOOKS -> stringResource(R.string.stat_looks)
    StatType.KARMA -> stringResource(R.string.stat_karma)
    StatType.ENERGY -> stringResource(R.string.stat_energy)
    StatType.STRESS -> stringResource(R.string.stat_stress)
    else -> stringResource(R.string.stat_health)
}
