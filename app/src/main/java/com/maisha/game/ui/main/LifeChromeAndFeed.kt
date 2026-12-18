package com.maisha.game.ui.main

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.model.BucketGoal
import com.maisha.game.data.model.BucketGoalKind
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.ChildhoodAptitude
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.SchoolStage
import com.maisha.game.domain.EventLogCategory
import com.maisha.game.domain.EventLogClassifier
import com.maisha.game.domain.EventLogTone
import com.maisha.game.domain.LifeArchetypeEngine
import com.maisha.game.domain.WeeklyChallengeProgress
import com.maisha.game.domain.YearQuest
import com.maisha.game.domain.YearQuestProgress
import com.maisha.game.domain.YearRecapBuilder
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.components.CountryFlag
import com.maisha.game.ui.components.FloatingStatDeltaPill
import com.maisha.game.ui.components.LifeArchetypeStrings
import com.maisha.game.ui.components.WorldUiHelper
import com.maisha.game.ui.components.MainTab
import com.maisha.game.ui.components.PersonAvatar
import com.maisha.game.ui.components.StageBackdropCanvas
import com.maisha.game.ui.components.StatDeltaEvent
import com.maisha.game.ui.components.StatType
import com.maisha.game.ui.components.resolveStageBackdrop
import com.maisha.game.ui.kit.DeltaChip
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.ListRow
import com.maisha.game.ui.kit.MiniStatOrb
import com.maisha.game.ui.kit.RollingMoneyText
import com.maisha.game.ui.kit.SectionHeader
import com.maisha.game.ui.kit.StatOrb
import com.maisha.game.ui.kit.StatOrbData
import com.maisha.game.ui.kit.StatOrbRow
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaMotion
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.icons.filled.ChevronRight
import com.maisha.game.util.formatMoney
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

private val JOURNAL_DELTA_REGEX = Regex("""\(([+\-]?\d+[^)]+)\)""")
private val DELTA_SPLIT_REGEX = Regex(""",\s*(?=[+\-])""")
private val FIRST_NUMBER_REGEX = Regex("""(\d[\d,]*)""")

internal val HERO_ORB_STAT_TYPES = setOf(
    StatType.HEALTH,
    StatType.HAPPINESS,
    StatType.SMARTS,
    StatType.LOOKS,
    StatType.ENERGY,
    StatType.STRESS,
    StatType.MONEY,
    StatType.NET_WORTH
)

@Immutable
internal data class JournalDeltaToken(
    val text: String,
    val isPositive: Boolean
)

@Immutable
internal data class LifeYearBlock(
    val age: Int,
    val entries: ImmutableList<LifeYearLogItem>
)

@Immutable
internal data class LifeYearLogItem(
    val text: String,
    val tone: EventLogTone,
    val category: EventLogCategory = EventLogCategory.GENERAL,
    val deltaTokens: ImmutableList<JournalDeltaToken> = persistentListOf()
)

internal fun parseJournalDeltaTokens(rawDelta: String?): ImmutableList<JournalDeltaToken> {
    if (rawDelta.isNullOrBlank()) return persistentListOf()
    return rawDelta.split(DELTA_SPLIT_REGEX)
        .mapNotNull { part ->
            val trimmed = part.trim()
            if (trimmed.isEmpty()) return@mapNotNull null
            val invertPolarity = trimmed.contains("stress", ignoreCase = true) ||
                trimmed.contains("heat", ignoreCase = true)
            val isNegativePrefix = trimmed.startsWith("-")
            val isPositive = if (isNegativePrefix) invertPolarity else !invertPolarity
            JournalDeltaToken(text = trimmed, isPositive = isPositive)
        }
        .toImmutableList()
}

internal fun parseLifeYearBlocks(entries: List<String>, currentAge: Int): ImmutableList<LifeYearBlock> {
    val blocks = ArrayList<Pair<Int, MutableList<LifeYearLogItem>>>(16)
    var curAge = currentAge
    var curEntries = ArrayList<LifeYearLogItem>(8)

    fun flushCurrentBlock() {
        if (curEntries.isEmpty()) return
        val last = blocks.lastOrNull()
        if (last != null && last.first == curAge) {
            last.second.addAll(curEntries)
        } else {
            blocks.add(curAge to curEntries.toMutableList())
        }
        curEntries = ArrayList(8)
    }

    for (raw in entries) {
        val trimmed = raw.trim()
        if (trimmed.startsWith("── Age ") ||
            (trimmed.startsWith("Age ") && trimmed.length <= 8 && trimmed.any { it.isDigit() })
        ) {
            flushCurrentBlock()
            curAge = trimmed.filter { it.isDigit() }.toIntOrNull() ?: curAge
        } else if (trimmed.isNotEmpty()) {
            val tone = EventLogClassifier.classify(trimmed)
            val category = EventLogClassifier.categorize(trimmed)
            val deltaBadge = JOURNAL_DELTA_REGEX.find(trimmed)?.groups?.get(1)?.value
            val cleanText = if (deltaBadge != null) {
                trimmed.replace("($deltaBadge)", "").trim().trimEnd(',', ';')
            } else {
                trimmed
            }
            curEntries.add(
                LifeYearLogItem(
                    text = cleanText,
                    tone = tone,
                    category = category,
                    deltaTokens = parseJournalDeltaTokens(deltaBadge)
                )
            )
        }
    }
    flushCurrentBlock()
    return blocks.map { (age, list) ->
        LifeYearBlock(age = age, entries = list.toImmutableList())
    }.toImmutableList()
}

internal enum class LifeStoryCategory(
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val tone: Tone
) {
    MILESTONE(R.string.life_cat_milestone, AppIcons.Achievements, Tone.WARM),
    CRIME(R.string.life_cat_crime, AppIcons.UnderworldHeat, Tone.DANGER),
    CAREER(R.string.life_cat_career, AppIcons.BusinessBuilding, Tone.BRAND),
    RELATIONSHIP(R.string.life_cat_relationship, AppIcons.NavFamily, Tone.DANGER),
    EDUCATION(R.string.life_cat_education, AppIcons.Education, Tone.INFO),
    HEALTH(R.string.life_cat_health, AppIcons.Health, Tone.DANGER),
    WEALTH(R.string.life_cat_wealth, AppIcons.MarketsChart, Tone.POSITIVE),
    GENERAL(R.string.life_cat_general, AppIcons.Sunrise, Tone.WARM)
}

internal fun resolveLifeStoryCategory(entry: LifeYearLogItem): LifeStoryCategory {
    if (entry.category == EventLogCategory.MILESTONE || entry.tone == EventLogTone.MILESTONE) {
        return LifeStoryCategory.MILESTONE
    }
    val lower = entry.text.lowercase()
    return when {
        entry.category == EventLogCategory.CRIME_DRAMA -> LifeStoryCategory.CRIME
        lower.contains("bought") || lower.contains("sold") || lower.contains("invest") ||
            lower.contains("profit") || lower.contains("dividend") || lower.contains("lottery") ||
            lower.contains("crypto") || lower.contains("wealth") || lower.contains("portfolio") ||
            lower.contains("savings") || lower.contains("salary increases") -> LifeStoryCategory.WEALTH
        lower.contains("school") || lower.contains("university") || lower.contains("exam") ||
            lower.contains("graduat") || lower.contains("study") || lower.contains("degree") ||
            lower.contains("clique") || lower.contains("aptitude") || lower.contains("detention") -> LifeStoryCategory.EDUCATION
        entry.category == EventLogCategory.CAREER_SCHOOL || lower.contains("hired") ||
            lower.contains("promot") || lower.contains("fired") || lower.contains("job") ||
            lower.contains("career") || lower.contains("interview") || lower.contains("work") ||
            lower.contains("business") -> LifeStoryCategory.CAREER
        entry.category == EventLogCategory.FAMILY_ROMANCE || lower.contains("marri") ||
            lower.contains("dating") || lower.contains("broke up") || lower.contains("divorce") ||
            lower.contains("child") || lower.contains("baby") || lower.contains("spouse") ||
            lower.contains("parent") || lower.contains("friend") || lower.contains("family") -> LifeStoryCategory.RELATIONSHIP
        entry.category == EventLogCategory.HEALTH_WELLNESS || lower.contains("doctor") ||
            lower.contains("hospital") || lower.contains("clinic") || lower.contains("sick") ||
            lower.contains("ill") || lower.contains("diet") || lower.contains("gym") ||
            lower.contains("wellness") || lower.contains("exhaustion") || lower.contains("health") -> LifeStoryCategory.HEALTH
        else -> LifeStoryCategory.GENERAL
    }
}

@Composable
internal fun resolveLocalizedOccupation(character: Character): String {
    val edu = character.education
    val activePrimary = !edu.expelled && edu.droppedOutFrom == null &&
        edu.stage == SchoolStage.PRIMARY && character.age <= 15
    val activeSecondary = !edu.expelled && edu.droppedOutFrom == null &&
        edu.stage == SchoolStage.SECONDARY && character.age <= 18 &&
        !(edu.currentGrade >= 4 && edu.kcseGrade != null && character.age >= 18)
    val activeUni = !edu.expelled && edu.droppedOutFrom == null &&
        edu.stage == SchoolStage.UNIVERSITY
    val activeJob = character.career.currentJob
    return when {
        character.criminalRecord.currentlyIncarcerated -> stringResource(R.string.life_stage_incarcerated)
        character.age <= 2 -> if (character.age == 0) {
            stringResource(R.string.life_stage_infant)
        } else {
            stringResource(R.string.life_stage_toddler)
        }
        character.age in 3..5 -> stringResource(R.string.life_stage_childhood)
        activePrimary -> stringResource(R.string.life_stage_primary)
        activeSecondary -> stringResource(R.string.life_stage_secondary)
        activeUni -> stringResource(R.string.life_stage_university)
        character.career.isRetired -> stringResource(R.string.life_stage_retired)
        activeJob != null -> activeJob.title
        character.businesses.isNotEmpty() -> stringResource(R.string.life_stage_entrepreneur)
        else -> stringResource(R.string.life_stage_unemployed)
    }
}

/**
 * Computes decade and milestone jump targets (`>= 40` year lives) present in [allBlocks].
 */
internal fun computeJumpToAges(allBlocks: List<LifeYearBlock>): ImmutableList<Int> {
    if (allBlocks.isEmpty()) return persistentListOf()
    val available = allBlocks.map { it.age }.toSet()
    val selected = LinkedHashSet<Int>()
    selected.add(allBlocks.first().age)
    val decades = allBlocks.map { (it.age / 10) * 10 }.distinct()
    for (d in decades) {
        if (d in available) {
            selected.add(d)
        } else {
            val closest = allBlocks.minByOrNull { kotlin.math.abs(it.age - d) }?.age
            if (closest != null) selected.add(closest)
        }
    }
    if (18 in available) selected.add(18)
    selected.add(allBlocks.last().age)
    return selected.sortedDescending().take(8).toImmutableList()
}

/**
 * 56dp redesigned Top Bar featuring avatar chip (opens dossier), name + age + country flag,
 * cash pill (opens financial breakdown), Settings gear, and collapsed mini stat orbs with anchored
 * [FloatingStatDeltaPill] overlays when the hero collapses on scroll or when viewing non-Life tabs.
 */
@Composable
internal fun LifeTopBar(
    character: Character,
    expression: Expression,
    showMiniOrbs: Boolean,
    activeEnergy: Int?,
    activeStress: Int?,
    pendingDeltas: ImmutableList<StatDeltaEvent>,
    onDeltaFinished: (Long) -> Unit,
    onViewCharacterStats: () -> Unit,
    onExpandFinances: () -> Unit,
    onOpenSettings: () -> Unit,
    onExpandHero: (() -> Unit)? = null,
    frameId: String? = null,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val incarcerated = character.criminalRecord.currentlyIncarcerated
    val occupationText = resolveLocalizedOccupation(character)
    val formattedCash = formatMoney(character.stats.money, character.countryCode)

    val containerBg = if (incarcerated) {
        lerp(tokens.surface, tokens.danger.container, 0.72f)
    } else {
        tokens.surface
    }
    val bottomBorder = if (incarcerated) tokens.danger.border else tokens.hairline

    val avatarCd = stringResource(R.string.life_hero_avatar_cd, character.name)
    val cashCd = stringResource(R.string.life_cash_chip_cd, formattedCash)
    val orbsExpandCd = stringResource(R.string.life_top_bar_orbs_cd)
    val cashDelta = remember(pendingDeltas) {
        pendingDeltas.find { it.type == StatType.MONEY || it.type == StatType.NET_WORTH }
    }
    val baseDensity = LocalDensity.current
    val topBarDensity = remember(baseDensity) {
        Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale.coerceAtMost(1.38f)
        )
    }

    CompositionLocalProvider(LocalDensity provides topBarDensity) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(containerBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 6.dp, vertical = 6.dp)
                .semantics { isTraversalGroup = true },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Avatar chip -> CharacterDossierSheet (>= 48dp touch area)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onViewCharacterStats)
                    .semantics(mergeDescendants = true) {
                        role = Role.Button
                        contentDescription = avatarCd
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(tokens.surfaceElevated)
                        .border(
                            width = 1.5.dp,
                            color = if (incarcerated) tokens.danger.accent else tokens.brand.accent,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    PersonAvatar(
                        avatarConfig = character.avatarConfig,
                        size = 34,
                        age = character.age,
                        expression = expression,
                        forPlayerCharacter = true,
                        useCachedBitmap = true,
                        hideFromAccessibility = true,
                        seed = "${character.gender.name}-${character.name}",
                        frameId = frameId
                    )
                }
            }

            // Center Identity + stage / collapsed mini orbs
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(
                        onClick = if (showMiniOrbs && onExpandHero != null) {
                            onExpandHero
                        } else {
                            onViewCharacterStats
                        }
                    ),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = character.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    CountryFlag(countryCode = character.countryCode, size = 12.dp)
                }

                Spacer(modifier = Modifier.height(2.dp))

                AnimatedContent(
                    targetState = showMiniOrbs,
                    transitionSpec = {
                        if (reducedMotion) fadeIn(snap()) togetherWith fadeOut(snap())
                        else fadeIn(tween(180)) togetherWith fadeOut(tween(150))
                    },
                    label = "topBarMiniOrbs"
                ) { collapsed ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AnimatedContent(
                            targetState = character.age,
                            transitionSpec = { MaishaMotion.ageFlipTransition(reducedMotion) },
                            label = "topBarAgeFlip"
                        ) { displayAge ->
                            Text(
                                text = stringResource(R.string.format_age, displayAge),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = if (incarcerated) tokens.danger.onContainer else tokens.brand.onContainer,
                                maxLines = 1,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (incarcerated) tokens.danger.container else tokens.brand.container)
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                        if (collapsed) {
                            MiniTopBarOrbStrip(
                                character = character,
                                activeEnergy = activeEnergy,
                                activeStress = activeStress,
                                pendingDeltas = pendingDeltas,
                                onDeltaFinished = onDeltaFinished,
                                modifier = Modifier.semantics {
                                    if (onExpandHero != null) {
                                        contentDescription = orbsExpandCd
                                    }
                                }
                            )
                        } else {
                            Text(
                                text = occupationText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (incarcerated) tokens.danger.onContainer else tokens.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Cash chip -> FinancialBreakdownSheet (>= 48dp touch height)
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .widthIn(min = 48.dp, max = 160.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onExpandFinances)
                    .semantics(mergeDescendants = true) {
                        role = Role.Button
                        contentDescription = cashCd
                    },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tokens.positive.container,
                    border = BorderStroke(1.dp, tokens.positive.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        RollingMoneyText(
                            amount = character.stats.money,
                            countryCode = character.countryCode,
                            style = TabularFigures.copy(fontSize = 11.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = tokens.positive.onContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = tokens.positive.accent,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }

                if (cashDelta != null) {
                    val onCashFinished = remember(cashDelta.id, onDeltaFinished) {
                        { onDeltaFinished(cashDelta.id) }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = 12.dp)
                    ) {
                        FloatingStatDeltaPill(
                            event = cashDelta,
                            onFinished = onCashFinished
                        )
                    }
                }
            }

            // Settings button (>= 48dp touch target)
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.content_desc_settings),
                    tint = tokens.inkSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = bottomBorder)
    }
    }
}

@Composable
private fun statDeltaOverlay(
    statType: StatType,
    pendingDeltas: ImmutableList<StatDeltaEvent>,
    onDeltaFinished: (Long) -> Unit,
    enabled: Boolean = true,
    staggerDelayMs: Int = 0,
    skipAnimation: Boolean = false
): (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? {
    if (!enabled) return null
    val event = remember(pendingDeltas, statType) {
        pendingDeltas.find { it.type == statType }
    } ?: return null
    val onDone = remember(event.id, onDeltaFinished) { { onDeltaFinished(event.id) } }
    return {
        FloatingStatDeltaPill(
            event = event,
            onFinished = onDone,
            staggerDelayMs = staggerDelayMs,
            skipAnimation = skipAnimation
        )
    }
}

@Composable
private fun MiniTopBarOrbStrip(
    character: Character,
    activeEnergy: Int?,
    activeStress: Int?,
    pendingDeltas: ImmutableList<StatDeltaEvent>,
    onDeltaFinished: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MiniStatOrb(
            label = stringResource(R.string.life_stat_short_health),
            value = character.stats.health,
            icon = AppIcons.Health,
            size = 21.dp,
            floatingDeltaOverlay = statDeltaOverlay(StatType.HEALTH, pendingDeltas, onDeltaFinished)
        )
        MiniStatOrb(
            label = stringResource(R.string.life_stat_short_happy),
            value = character.stats.happiness,
            icon = AppIcons.Happiness,
            size = 21.dp,
            floatingDeltaOverlay = statDeltaOverlay(StatType.HAPPINESS, pendingDeltas, onDeltaFinished)
        )
        MiniStatOrb(
            label = stringResource(R.string.life_stat_short_smarts),
            value = character.stats.smarts,
            icon = AppIcons.Smarts,
            size = 21.dp,
            floatingDeltaOverlay = statDeltaOverlay(StatType.SMARTS, pendingDeltas, onDeltaFinished)
        )
        MiniStatOrb(
            label = stringResource(R.string.life_stat_short_looks),
            value = character.stats.looks,
            icon = AppIcons.Looks,
            size = 21.dp,
            floatingDeltaOverlay = statDeltaOverlay(StatType.LOOKS, pendingDeltas, onDeltaFinished)
        )
        if (activeEnergy != null) {
            MiniStatOrb(
                label = stringResource(R.string.life_stat_short_energy),
                value = activeEnergy,
                icon = AppIcons.NavActions,
                size = 21.dp,
                floatingDeltaOverlay = statDeltaOverlay(StatType.ENERGY, pendingDeltas, onDeltaFinished)
            )
        } else if (activeStress != null) {
            MiniStatOrb(
                label = stringResource(R.string.life_stat_short_stress),
                value = activeStress,
                icon = AppIcons.UnderworldHeat,
                invertPolarity = true,
                size = 21.dp,
                floatingDeltaOverlay = statDeltaOverlay(StatType.STRESS, pendingDeltas, onDeltaFinished)
            )
        }
    }
}

@Composable
internal fun buildHeroOrbItems(
    character: Character,
    activeEnergy: Int?,
    activeStress: Int?,
    pendingDeltas: ImmutableList<StatDeltaEvent>,
    onDeltaFinished: (Long) -> Unit,
    showFloatingPills: Boolean,
    onOrbClick: () -> Unit,
    skipAgeUpAnimation: Boolean = false
): ImmutableList<StatOrbData> {
    val healthDelta = remember(pendingDeltas) { pendingDeltas.find { it.type == StatType.HEALTH }?.delta ?: 0 }
    val happyDelta = remember(pendingDeltas) { pendingDeltas.find { it.type == StatType.HAPPINESS }?.delta ?: 0 }
    val smartsDelta = remember(pendingDeltas) { pendingDeltas.find { it.type == StatType.SMARTS }?.delta ?: 0 }
    val looksDelta = remember(pendingDeltas) { pendingDeltas.find { it.type == StatType.LOOKS }?.delta ?: 0 }

    val list = ArrayList<StatOrbData>(5)
    list.add(
        StatOrbData(
            id = "health",
            label = stringResource(R.string.life_stat_short_health),
            value = character.stats.health,
            icon = AppIcons.Health,
            delta = healthDelta,
            onClick = onOrbClick,
            floatingDeltaOverlay = statDeltaOverlay(
                statType = StatType.HEALTH,
                pendingDeltas = pendingDeltas,
                onDeltaFinished = onDeltaFinished,
                enabled = showFloatingPills,
                staggerDelayMs = 0,
                skipAnimation = skipAgeUpAnimation
            )
        )
    )
    list.add(
        StatOrbData(
            id = "happy",
            label = stringResource(R.string.life_stat_short_happy),
            value = character.stats.happiness,
            icon = AppIcons.Happiness,
            delta = happyDelta,
            onClick = onOrbClick,
            floatingDeltaOverlay = statDeltaOverlay(
                statType = StatType.HAPPINESS,
                pendingDeltas = pendingDeltas,
                onDeltaFinished = onDeltaFinished,
                enabled = showFloatingPills,
                staggerDelayMs = MaishaMotion.AGE_UP_ORB_STAGGER_MS,
                skipAnimation = skipAgeUpAnimation
            )
        )
    )
    list.add(
        StatOrbData(
            id = "smarts",
            label = stringResource(R.string.life_stat_short_smarts),
            value = character.stats.smarts,
            icon = AppIcons.Smarts,
            delta = smartsDelta,
            onClick = onOrbClick,
            floatingDeltaOverlay = statDeltaOverlay(
                statType = StatType.SMARTS,
                pendingDeltas = pendingDeltas,
                onDeltaFinished = onDeltaFinished,
                enabled = showFloatingPills,
                staggerDelayMs = MaishaMotion.AGE_UP_ORB_STAGGER_MS * 2,
                skipAnimation = skipAgeUpAnimation
            )
        )
    )
    list.add(
        StatOrbData(
            id = "looks",
            label = stringResource(R.string.life_stat_short_looks),
            value = character.stats.looks,
            icon = AppIcons.Looks,
            delta = looksDelta,
            onClick = onOrbClick,
            floatingDeltaOverlay = statDeltaOverlay(
                statType = StatType.LOOKS,
                pendingDeltas = pendingDeltas,
                onDeltaFinished = onDeltaFinished,
                enabled = showFloatingPills,
                staggerDelayMs = MaishaMotion.AGE_UP_ORB_STAGGER_MS * 3,
                skipAnimation = skipAgeUpAnimation
            )
        )
    )
    if (activeEnergy != null) {
        val energyDelta = remember(pendingDeltas) { pendingDeltas.find { it.type == StatType.ENERGY }?.delta ?: 0 }
        list.add(
            StatOrbData(
                id = "energy",
                label = stringResource(R.string.life_stat_short_energy),
                value = activeEnergy,
                icon = AppIcons.NavActions,
                delta = energyDelta,
                onClick = onOrbClick,
                floatingDeltaOverlay = statDeltaOverlay(
                    statType = StatType.ENERGY,
                    pendingDeltas = pendingDeltas,
                    onDeltaFinished = onDeltaFinished,
                    enabled = showFloatingPills,
                    staggerDelayMs = MaishaMotion.AGE_UP_ORB_STAGGER_MS * 4,
                    skipAnimation = skipAgeUpAnimation
                )
            )
        )
    } else if (activeStress != null) {
        val stressDelta = remember(pendingDeltas) { pendingDeltas.find { it.type == StatType.STRESS }?.delta ?: 0 }
        list.add(
            StatOrbData(
                id = "stress",
                label = stringResource(R.string.life_stat_short_stress),
                value = activeStress,
                icon = AppIcons.UnderworldHeat,
                delta = stressDelta,
                invertPolarity = true,
                onClick = onOrbClick,
                floatingDeltaOverlay = statDeltaOverlay(
                    statType = StatType.STRESS,
                    pendingDeltas = pendingDeltas,
                    onDeltaFinished = onDeltaFinished,
                    enabled = showFloatingPills,
                    staggerDelayMs = MaishaMotion.AGE_UP_ORB_STAGGER_MS * 4,
                    skipAnimation = skipAgeUpAnimation
                )
            )
        )
    }
    return list.toImmutableList()
}

internal val COMPACT_HERO_MAX_HEIGHT = 220.dp

internal fun compactHeroMaxHeightForFontScale(fontScale: Float): Dp =
    if (fontScale >= 1.45f) 326.dp else COMPACT_HERO_MAX_HEIGHT

/**
 * Collapsing Hero Scene (`220.dp -> 0.dp`, expanding cleanly to `326.dp` at large font scales)
 * rendered directly above the compact Life feed inside a vertical [Column] so it never overlaps
 * or covers the feed on short `640.dp` viewports.
 */
@Composable
internal fun CompactLifeHeroScene(
    character: Character,
    netWorth: Int,
    expression: Expression,
    activeEnergy: Int?,
    activeStress: Int?,
    pendingDeltas: ImmutableList<StatDeltaEvent>,
    onDeltaFinished: (Long) -> Unit,
    heroHeightDp: Dp,
    collapseFraction: Float,
    onOpenDossier: () -> Unit,
    modifier: Modifier = Modifier,
    skipAgeUpAnimation: Boolean = false,
    frameId: String? = null
) {
    if (heroHeightDp <= 0.5.dp) return
    val tokens = MaishaKitTheme.tokens
    val useGlass = LocalPerformanceTier.current == PerformanceTier.HIGH
    val stageType = remember(
        character.criminalRecord.currentlyIncarcerated,
        character.stats.health,
        character.age,
        character.education.stage
    ) { resolveStageBackdrop(character) }
    val chapterKey = remember(character.age, netWorth, character.criminalRecord.currentlyIncarcerated) {
        LifeArchetypeEngine.resolveChapterKey(character, netWorth)
    }
    val chapterTitle = stringResource(LifeArchetypeStrings.chapterStringRes(chapterKey))
    val eraLabel = if (character.worldState.enabled) {
        WorldUiHelper.eraLabel(character.worldState.activeEraTitleKey)
    } else {
        null
    }
    val displayChapterTitle = if (eraLabel != null) {
        stringResource(R.string.world_chapter_with_era_fmt, chapterTitle, eraLabel)
    } else {
        chapterTitle
    }
    val occupationText = resolveLocalizedOccupation(character)
    val incarcerated = character.criminalRecord.currentlyIncarcerated
    val heroAvatarCd = stringResource(R.string.life_hero_avatar_cd, character.name)
    val stageAccent = if (incarcerated) tokens.danger else tokens.warm

    val orbItems = buildHeroOrbItems(
        character = character,
        activeEnergy = activeEnergy,
        activeStress = activeStress,
        pendingDeltas = pendingDeltas,
        onDeltaFinished = onDeltaFinished,
        showFloatingPills = collapseFraction < 0.5f,
        onOrbClick = onOpenDossier,
        skipAgeUpAnimation = skipAgeUpAnimation
    )

    val fadeBg = tokens.canvas
    val isLargeScale = LocalDensity.current.fontScale >= 1.45f
    val maxHeroHeight = compactHeroMaxHeightForFontScale(LocalDensity.current.fontScale)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heroHeightDp)
            .clipToBounds()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(maxHeroHeight)
                .graphicsLayer {
                    translationY = -collapseFraction * 52f
                    alpha = (1f - collapseFraction * 1.25f).coerceIn(0f, 1f)
                }
        ) {
            StageBackdropCanvas(
                stageType = stageType,
                modifier = Modifier.fillMaxSize()
            )
            // Bottom canvas fade keeps orbs & chapter title crisp across both light & dark backdrops.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.55f to fadeBg.copy(alpha = 0.25f),
                            1f to fadeBg
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                val heroAvatarOuter = if (isLargeScale) 68.dp else 84.dp
                val heroAvatarInner = if (isLargeScale) 64 else 80
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenDossier)
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            contentDescription = heroAvatarCd
                        }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(heroAvatarOuter)
                            .clip(RoundedCornerShape(22.dp))
                            .background(tokens.surface.copy(alpha = 0.85f))
                            .border(2.dp, stageAccent.accent, RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        PersonAvatar(
                            avatarConfig = character.avatarConfig,
                            size = heroAvatarInner,
                            age = character.age,
                            expression = expression,
                            forPlayerCharacter = true,
                            useCachedBitmap = false,
                            hideFromAccessibility = true,
                            seed = "${character.gender.name}-${character.name}",
                            frameId = frameId
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StatusPill(
                            label = stringResource(R.string.life_hero_chapter_fmt, occupationText),
                            tone = if (incarcerated) Tone.DANGER else Tone.WARM,
                            leadingIcon = if (incarcerated) AppIcons.Lock else AppIcons.Sunrise
                        )
                        Text(
                            text = displayChapterTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = tokens.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = tokens.surface.copy(alpha = if (useGlass) 0.88f else 0.96f),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .border(1.dp, tokens.hairline, RoundedCornerShape(18.dp))
                ) {
                    StatOrbRow(
                        items = orbItems,
                        orbSize = 46.dp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = tokens.hairline,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

/**
 * Wide / tablet / landscape (`>= 600.dp`) left hero pane hosting the live mood-synced portrait,
 * chapter identity, financial quick tile, and wrapping [StatOrb]s.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WideLifeHeroPane(
    character: Character,
    netWorth: Int,
    expression: Expression,
    activeEnergy: Int?,
    activeStress: Int?,
    pendingDeltas: ImmutableList<StatDeltaEvent>,
    onDeltaFinished: (Long) -> Unit,
    onOpenDossier: () -> Unit,
    onExpandFinances: () -> Unit,
    modifier: Modifier = Modifier,
    skipAgeUpAnimation: Boolean = false,
    frameId: String? = null
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val animatedNetWorth by animateIntAsState(
        targetValue = netWorth,
        animationSpec = MaishaMotion.tweenSpec(reducedMotion = reducedMotion || skipAgeUpAnimation),
        label = "wideHeroNetWorth"
    )
    val stageType = remember(
        character.criminalRecord.currentlyIncarcerated,
        character.stats.health,
        character.age,
        character.education.stage
    ) { resolveStageBackdrop(character) }
    val chapterKey = remember(character.age, netWorth, character.criminalRecord.currentlyIncarcerated) {
        LifeArchetypeEngine.resolveChapterKey(character, netWorth)
    }
    val chapterTitle = stringResource(LifeArchetypeStrings.chapterStringRes(chapterKey))
    val eraLabel = if (character.worldState.enabled) {
        WorldUiHelper.eraLabel(character.worldState.activeEraTitleKey)
    } else {
        null
    }
    val displayChapterTitle = if (eraLabel != null) {
        stringResource(R.string.world_chapter_with_era_fmt, chapterTitle, eraLabel)
    } else {
        chapterTitle
    }
    val occupationText = resolveLocalizedOccupation(character)
    val incarcerated = character.criminalRecord.currentlyIncarcerated
    val orbItems = buildHeroOrbItems(
        character = character,
        activeEnergy = activeEnergy,
        activeStress = activeStress,
        pendingDeltas = pendingDeltas,
        onDeltaFinished = onDeltaFinished,
        showFloatingPills = true,
        onOrbClick = onOpenDossier,
        skipAgeUpAnimation = skipAgeUpAnimation
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(tokens.surfaceElevated)
            .drawBehind {
                drawLine(
                    color = tokens.hairline,
                    start = Offset(size.width, 0f),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }
    ) {
        StageBackdropCanvas(
            stageType = stageType,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .align(Alignment.TopCenter)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        1f to tokens.surfaceElevated
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(tokens.surface.copy(alpha = 0.88f))
                    .border(
                        width = 2.dp,
                        color = if (incarcerated) tokens.danger.accent else tokens.brand.accent,
                        shape = RoundedCornerShape(24.dp)
                    )
                    .clickable(onClick = onOpenDossier),
                contentAlignment = Alignment.Center
            ) {
                PersonAvatar(
                    avatarConfig = character.avatarConfig,
                    size = 88,
                    age = character.age,
                    expression = expression,
                    forPlayerCharacter = true,
                    useCachedBitmap = false,
                    hideFromAccessibility = true,
                    seed = "${character.gender.name}-${character.name}",
                    frameId = frameId
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StatusPill(
                    label = stringResource(R.string.life_hero_chapter_fmt, occupationText),
                    tone = if (incarcerated) Tone.DANGER else Tone.WARM,
                    leadingIcon = if (incarcerated) AppIcons.Lock else AppIcons.Sunrise
                )
                Text(
                    text = displayChapterTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = tokens.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            LedgeCard(
                variant = LedgeCardVariant.RAISED,
                tone = Tone.NEUTRAL,
                hasLedge = true,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = 3
                ) {
                    orbItems.forEach { item ->
                        StatOrb(
                            label = item.label,
                            value = item.value,
                            icon = item.icon,
                            delta = item.delta,
                            invertPolarity = item.invertPolarity,
                            size = 46.dp,
                            onClick = item.onClick,
                            floatingDeltaOverlay = item.floatingDeltaOverlay,
                            modifier = Modifier.widthIn(min = 66.dp)
                        )
                    }
                }
            }

            ListRow(
                title = stringResource(R.string.label_net_worth),
                subtitle = formatMoney(animatedNetWorth, character.countryCode),
                icon = AppIcons.MarketsChart,
                tone = if (netWorth >= 0) Tone.POSITIVE else Tone.DANGER,
                variant = LedgeCardVariant.FLAT,
                onClick = onExpandFinances
            )
        }
    }
}

/**
 * Post Age-Up top feed card displaying localized summary metrics with animated count-up numbers
 * obeying [LocalReducedMotion].
 */
@Composable
internal fun YearRecapFeedCard(
    age: Int,
    countryCode: String,
    facts: ImmutableList<YearRecapBuilder.Fact>,
    lines: ImmutableList<String>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    skipAnimation: Boolean = false
) {
    val tokens = MaishaKitTheme.tokens
    val dismissLabel = stringResource(R.string.btn_dismiss_year_recap)

    LedgeCard(
        modifier = modifier,
        variant = LedgeCardVariant.TINTED,
        tone = Tone.WARM,
        hasLedge = true,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(tokens.warm.accent.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Sunrise,
                            contentDescription = null,
                            tint = tokens.warm.accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.life_year_recap_title, age),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black,
                        color = tokens.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = dismissLabel,
                        tint = tokens.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (facts.isNotEmpty()) {
                facts.forEach { fact ->
                    AnimatedYearRecapFactRow(
                        ageKey = age,
                        fact = fact,
                        countryCode = countryCode,
                        skipAnimation = skipAnimation
                    )
                }
            } else {
                lines.forEach { line ->
                    AnimatedYearRecapTextRow(
                        ageKey = age,
                        rawLine = line,
                        skipAnimation = skipAnimation
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedYearRecapFactRow(
    ageKey: Int,
    fact: YearRecapBuilder.Fact,
    countryCode: String,
    skipAnimation: Boolean = false
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val instant = reducedMotion || skipAnimation
    val animValue = remember(ageKey, fact.type, fact.value) {
        androidx.compose.animation.core.Animatable(
            if (instant || fact.value <= 0) fact.value.toFloat() else 0f
        )
    }
    androidx.compose.runtime.LaunchedEffect(ageKey, fact.type, fact.value, instant) {
        if (!instant && fact.value > 0) {
            animValue.snapTo(0f)
            animValue.animateTo(
                targetValue = fact.value.toFloat(),
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        } else {
            animValue.snapTo(fact.value.toFloat())
        }
    }
    val currentVal = animValue.value.toInt()
    val rendered = when (fact.type) {
        YearRecapBuilder.FactType.CASH_UP -> stringResource(R.string.year_recap_cash_up, formatMoney(currentVal, countryCode))
        YearRecapBuilder.FactType.CASH_DOWN -> stringResource(R.string.year_recap_cash_down, formatMoney(currentVal, countryCode))
        YearRecapBuilder.FactType.SAVINGS_INTEREST -> stringResource(R.string.year_recap_savings_interest, formatMoney(currentVal, countryCode))
        YearRecapBuilder.FactType.PORTFOLIO_UP -> stringResource(R.string.year_recap_portfolio_up, formatMoney(currentVal, countryCode))
        YearRecapBuilder.FactType.PORTFOLIO_DOWN -> stringResource(R.string.year_recap_portfolio_down, formatMoney(currentVal, countryCode))
        YearRecapBuilder.FactType.VISA_TICK -> stringResource(R.string.year_recap_visa_tick, currentVal)
        YearRecapBuilder.FactType.CULTURE_SHOCK -> stringResource(R.string.year_recap_culture_shock)
        YearRecapBuilder.FactType.ILLNESS -> stringResource(R.string.year_recap_illness)
        YearRecapBuilder.FactType.PROMOTION -> stringResource(R.string.year_recap_promotion)
        YearRecapBuilder.FactType.QUEST_STREAK -> stringResource(R.string.year_recap_quest_streak, currentVal)
        YearRecapBuilder.FactType.QUESTS_DONE -> stringResource(R.string.year_recap_quests_done, currentVal)
    }
    val rowTone = when (fact.type) {
        YearRecapBuilder.FactType.CASH_DOWN,
        YearRecapBuilder.FactType.PORTFOLIO_DOWN,
        YearRecapBuilder.FactType.CULTURE_SHOCK,
        YearRecapBuilder.FactType.ILLNESS -> Tone.DANGER
        YearRecapBuilder.FactType.PROMOTION,
        YearRecapBuilder.FactType.QUEST_STREAK,
        YearRecapBuilder.FactType.QUESTS_DONE -> Tone.WARM
        YearRecapBuilder.FactType.VISA_TICK -> Tone.INFO
        else -> Tone.POSITIVE
    }
    val rowColor = tokens.resolve(rowTone).accent
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(rowColor)
        )
        Text(
            text = rendered,
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = tokens.inkPrimary
        )
    }
}

@Composable
private fun AnimatedYearRecapTextRow(
    ageKey: Int,
    rawLine: String,
    skipAnimation: Boolean = false
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val instant = reducedMotion || skipAnimation
    val match = remember(rawLine) { FIRST_NUMBER_REGEX.find(rawLine) }
    val targetInt = remember(match) {
        match?.value?.replace(",", "")?.toIntOrNull() ?: 0
    }
    val animValue = remember(ageKey, rawLine) {
        androidx.compose.animation.core.Animatable(
            if (instant || targetInt <= 0) targetInt.toFloat() else 0f
        )
    }
    androidx.compose.runtime.LaunchedEffect(ageKey, rawLine, instant) {
        if (!instant && targetInt > 0) {
            animValue.snapTo(0f)
            animValue.animateTo(
                targetValue = targetInt.toFloat(),
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        } else {
            animValue.snapTo(targetInt.toFloat())
        }
    }
    val displayText = if (match != null && targetInt > 0) {
        val countInt = animValue.value.toInt()
        val formattedCount = if (match.value.contains(",")) {
            java.text.NumberFormat.getIntegerInstance().format(countInt)
        } else {
            countInt.toString()
        }
        rawLine.replaceFirst(match.value, formattedCount)
    } else {
        rawLine
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(tokens.warm.accent)
        )
        Text(
            text = displayText,
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = tokens.inkPrimary
        )
    }
}

/**
 * Goals row replacing `UnifiedYearAgendaStrip` with circular progress-ring pills for
 * Weekly Challenge, Year Quests, and active Bucket Goal opening existing sheets.
 */
@Composable
internal fun GoalsRingRow(
    quests: ImmutableList<YearQuest>,
    progress: ImmutableList<YearQuestProgress>,
    weeklyProgress: WeeklyChallengeProgress?,
    activeGoal: BucketGoal?,
    completedBucketCount: Int,
    totalBucketCount: Int,
    onOpenWeeklyChallenge: () -> Unit,
    onOpenQuests: () -> Unit,
    onOpenBucketList: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (weeklyProgress == null && quests.isEmpty() && activeGoal == null && totalBucketCount == 0) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            weeklyProgress?.let { wp ->
                val ratioText = stringResource(
                    R.string.life_goal_ratio_fmt,
                    wp.completedCount,
                    wp.totalCount.coerceAtLeast(1)
                )
                GoalRingPill(
                    label = stringResource(R.string.life_goal_weekly_label),
                    ratioText = ratioText,
                    progressFraction = wp.overallFraction,
                    tone = if (wp.isClaimed) Tone.POSITIVE else Tone.WARM,
                    onClick = onOpenWeeklyChallenge
                )
            }

            if (quests.isNotEmpty()) {
                val completedQuests = progress.count { it.completed }
                val ratioText = stringResource(
                    R.string.life_goal_ratio_fmt,
                    completedQuests,
                    quests.size
                )
                GoalRingPill(
                    label = stringResource(R.string.life_goal_quests_label),
                    ratioText = ratioText,
                    progressFraction = completedQuests.toFloat() / quests.size.coerceAtLeast(1).toFloat(),
                    tone = if (completedQuests >= quests.size) Tone.POSITIVE else Tone.BRAND,
                    onClick = onOpenQuests
                )
            }

            if (activeGoal != null || totalBucketCount > 0) {
                val ratioText = if (totalBucketCount > 0) {
                    stringResource(R.string.life_goal_ratio_fmt, completedBucketCount, totalBucketCount)
                } else {
                    stringResource(R.string.life_goal_bucket_active)
                }
                val fraction = when {
                    totalBucketCount > 0 && completedBucketCount > 0 ->
                        completedBucketCount.toFloat() / totalBucketCount.toFloat()
                    activeGoal != null && activeGoal.commitmentPaid > 0 -> 0.5f
                    activeGoal != null -> 0.2f
                    else -> 0f
                }
                GoalRingPill(
                    label = activeGoal?.let { bucketGoalShortLabel(it.kind) }
                        ?: stringResource(R.string.life_goal_bucket_label),
                    ratioText = ratioText,
                    progressFraction = fraction,
                    tone = Tone.INFO,
                    onClick = if (activeGoal != null) onOpenQuests else onOpenBucketList
                )
            }
        }
    }
}

@Composable
private fun bucketGoalShortLabel(kind: BucketGoalKind): String = when (kind) {
    BucketGoalKind.OWN_HOME -> stringResource(R.string.bucket_own_home_title)
    BucketGoalKind.REACH_FAME -> stringResource(R.string.bucket_reach_fame_title)
    BucketGoalKind.START_BUSINESS -> stringResource(R.string.bucket_start_business_title)
    BucketGoalKind.WIN_OFFICE -> stringResource(R.string.bucket_win_office_title)
    BucketGoalKind.RAISE_CHILD -> stringResource(R.string.bucket_raise_child_title)
    BucketGoalKind.HIT_WEALTH -> stringResource(R.string.bucket_hit_wealth_title)
    BucketGoalKind.MASTER_SKILL -> stringResource(R.string.bucket_master_skill_title)
}

@Composable
private fun GoalRingPill(
    label: String,
    ratioText: String,
    progressFraction: Float,
    tone: Tone,
    onClick: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val toneColors = tokens.resolve(tone)
    val reducedMotion = LocalReducedMotion.current
    val clamped = progressFraction.coerceIn(0f, 1f)
    val sweep by animateFloatAsState(
        targetValue = clamped * 360f,
        animationSpec = if (reducedMotion) snap() else tween(360, easing = FastOutSlowInEasing),
        label = "goalRingSweep"
    )
    val trackColor = tokens.surfaceSunken
    val accent = toneColors.accent
    val pillCd = stringResource(R.string.life_goal_cd_fmt, label, ratioText)

    Surface(
        shape = RoundedCornerShape(99.dp),
        color = tokens.surface,
        border = BorderStroke(1.dp, toneColors.border),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(99.dp))
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = pillCd
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .drawWithCache {
                        val strokeW = 3.dp.toPx()
                        val stroke = Stroke(width = strokeW, cap = StrokeCap.Round)
                        val inset = strokeW / 2f + 1.dp.toPx()
                        val tl = Offset(inset, inset)
                        val arcSize = Size(
                            (size.width - inset * 2f).coerceAtLeast(1f),
                            (size.height - inset * 2f).coerceAtLeast(1f)
                        )
                        onDrawBehind {
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = tl,
                                size = arcSize,
                                style = stroke
                            )
                            if (sweep > 0.5f) {
                                drawArc(
                                    color = accent,
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = tl,
                                    size = arcSize,
                                    style = stroke
                                )
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
            }

            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = ratioText,
                    style = TabularFigures,
                    fontSize = 10.sp,
                    color = toneColors.onContainer,
                    maxLines = 1
                )
            }
        }
    }
}

private data class PriorityCardModel(
    val icon: ImageVector,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    val tone: Tone,
    val badgeTextRes: Int? = null,
    val onClick: () -> Unit
)

/**
 * `THIS YEAR` feed section showcasing 2–3 actionable priority [ListRow] cards built from `ui/kit/`.
 */
@Composable
internal fun ThisYearPrioritySection(
    character: Character,
    projectedNetCashFlow: Int,
    weeklyChallengeProgress: WeeklyChallengeProgress?,
    onOpenWeeklyChallenge: () -> Unit,
    onExploreChildhoodAptitude: (ChildhoodAptitude) -> Unit,
    onMingleWithSchoolClique: () -> Unit,
    onRequestCurfewExtension: () -> Unit,
    onWorkPipDeliverable: () -> Unit,
    onViewCharacterStats: () -> Unit,
    onOpenTab: (MainTab) -> Unit,
    onExpandFinances: () -> Unit,
    modifier: Modifier = Modifier
) {
    val priorities = remember(
        character,
        projectedNetCashFlow,
        weeklyChallengeProgress
    ) {
        val list = ArrayList<PriorityCardModel>(4)
        if (character.criminalRecord.currentlyIncarcerated) {
            list.add(
                PriorityCardModel(
                    icon = AppIcons.UnderworldHeat,
                    titleRes = R.string.life_priority_prison_title,
                    descRes = R.string.life_priority_prison_desc,
                    tone = Tone.DANGER,
                    onClick = { onOpenTab(MainTab.ACTIONS) }
                )
            )
            if (character.family.any { it.alive && !it.interactedThisYear }) {
                list.add(
                    PriorityCardModel(
                        icon = AppIcons.NavFamily,
                        titleRes = R.string.life_priority_family_title,
                        descRes = R.string.life_priority_family_desc,
                        tone = Tone.INFO,
                        onClick = { onOpenTab(MainTab.FAMILY) }
                    )
                )
            }
            return@remember list.take(3).toImmutableList()
        }

        if (character.stats.health < 40 || character.activeConditions.isNotEmpty()) {
            list.add(
                PriorityCardModel(
                    icon = AppIcons.Health,
                    titleRes = R.string.strip_action_health_title,
                    descRes = R.string.strip_action_health_desc,
                    tone = Tone.DANGER,
                    onClick = { onOpenTab(MainTab.ACTIONS) }
                )
            )
        }
        if (character.career.onPip) {
            list.add(
                PriorityCardModel(
                    icon = AppIcons.BusinessBuilding,
                    titleRes = R.string.strip_action_pip_title,
                    descRes = R.string.strip_action_pip_desc,
                    tone = Tone.DANGER,
                    onClick = onWorkPipDeliverable
                )
            )
        }
        val activeInSchool = character.education.droppedOutFrom == null &&
            !character.education.expelled &&
            (character.education.stage == SchoolStage.UNIVERSITY ||
                (character.education.stage == SchoolStage.PRIMARY && character.age <= 15) ||
                (character.education.stage == SchoolStage.SECONDARY && character.age <= 18 &&
                    !(character.education.currentGrade >= 4 &&
                        character.education.kcseGrade != null &&
                        character.age >= 18)))
        if (activeInSchool &&
            !character.education.examPrepDoneThisYear &&
            character.education.pendingExams.any { it.yearsUntilDue <= 0 }
        ) {
            list.add(
                PriorityCardModel(
                    icon = AppIcons.Education,
                    titleRes = R.string.life_priority_exam_title,
                    descRes = R.string.life_priority_exam_desc,
                    tone = Tone.WARNING,
                    onClick = { onOpenTab(MainTab.CAREER) }
                )
            )
        }
        if (character.stats.happiness < 35) {
            list.add(
                PriorityCardModel(
                    icon = AppIcons.Happiness,
                    titleRes = R.string.strip_action_happiness_title,
                    descRes = R.string.strip_action_happiness_desc,
                    tone = Tone.WARNING,
                    onClick = { onOpenTab(MainTab.ACTIONS) }
                )
            )
        }
        if (character.age in 4..10 && !character.education.aptitudeExploredThisYear) {
            val aptitude = character.education.childhoodAptitude.takeIf { it != ChildhoodAptitude.NONE }
                ?: ChildhoodAptitude.ATHLETICS
            list.add(
                PriorityCardModel(
                    icon = AppIcons.Childhood,
                    titleRes = R.string.strip_action_aptitude_title,
                    descRes = R.string.strip_action_aptitude_desc,
                    tone = Tone.BRAND,
                    onClick = { onExploreChildhoodAptitude(aptitude) }
                )
            )
        }
        if (character.age in 11..14 && character.education.cliqueStanding < 60) {
            list.add(
                PriorityCardModel(
                    icon = AppIcons.SchoolClub,
                    titleRes = R.string.strip_action_clique_title,
                    descRes = R.string.strip_action_clique_desc,
                    tone = Tone.INFO,
                    onClick = onMingleWithSchoolClique
                )
            )
        }
        if (character.age in 15..17 && character.education.curfewHour < 24) {
            list.add(
                PriorityCardModel(
                    icon = AppIcons.Sunrise,
                    titleRes = R.string.strip_action_curfew_title,
                    descRes = R.string.strip_action_curfew_desc,
                    tone = Tone.INFO,
                    onClick = onRequestCurfewExtension
                )
            )
        }
        if (character.age == 18) {
            list.add(
                PriorityCardModel(
                    icon = AppIcons.LicenseBadge,
                    titleRes = R.string.strip_action_adulthood_title,
                    descRes = R.string.strip_action_adulthood_desc,
                    tone = Tone.WARM,
                    onClick = onViewCharacterStats
                )
            )
        }
        if (!character.career.isRetired &&
            character.career.currentJob != null &&
            !character.career.officeWorkActionDoneThisYear
        ) {
            list.add(
                PriorityCardModel(
                    icon = AppIcons.BusinessBuilding,
                    titleRes = R.string.life_priority_work_title,
                    descRes = R.string.life_priority_work_desc,
                    tone = Tone.BRAND,
                    onClick = { onOpenTab(MainTab.CAREER) }
                )
            )
        } else if (character.age >= 18 &&
            !character.career.isRetired &&
            !activeInSchool &&
            character.career.currentJob == null &&
            character.businesses.isEmpty()
        ) {
            list.add(
                PriorityCardModel(
                    icon = AppIcons.BusinessBuilding,
                    titleRes = R.string.life_priority_job_search_title,
                    descRes = R.string.life_priority_job_search_desc,
                    tone = Tone.INFO,
                    onClick = { onOpenTab(MainTab.CAREER) }
                )
            )
        }
        if (character.age >= 14 &&
            !character.career.isRetired &&
            !character.career.sideHustleDoneThisYear
        ) {
            list.add(
                PriorityCardModel(
                    icon = AppIcons.SideHustle,
                    titleRes = R.string.life_priority_hustle_title,
                    descRes = R.string.life_priority_hustle_desc,
                    tone = Tone.POSITIVE,
                    onClick = { onOpenTab(MainTab.ACTIONS) }
                )
            )
        }
        if (character.age >= 18 && projectedNetCashFlow < 0) {
            list.add(
                PriorityCardModel(
                    icon = AppIcons.MarketsChart,
                    titleRes = R.string.life_priority_cashflow_title,
                    descRes = R.string.life_priority_cashflow_desc,
                    tone = Tone.WARNING,
                    onClick = onExpandFinances
                )
            )
        }
        if (weeklyChallengeProgress != null && !weeklyChallengeProgress.isAllCompleted) {
            list.add(
                PriorityCardModel(
                    icon = AppIcons.Achievements,
                    titleRes = R.string.strip_action_challenge_title,
                    descRes = R.string.strip_action_challenge_desc,
                    tone = Tone.WARM,
                    onClick = onOpenWeeklyChallenge
                )
            )
        }
        if (character.family.any { it.alive && !it.interactedThisYear }) {
            list.add(
                PriorityCardModel(
                    icon = AppIcons.NavFamily,
                    titleRes = R.string.life_priority_family_title,
                    descRes = R.string.life_priority_family_desc,
                    tone = Tone.POSITIVE,
                    onClick = { onOpenTab(MainTab.FAMILY) }
                )
            )
        }
        list.take(3).toImmutableList()
    }

    if (priorities.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SectionHeader(
            title = stringResource(R.string.life_this_year_title),
            subtitle = stringResource(R.string.life_this_year_subtitle, character.age),
            icon = AppIcons.Sunrise,
            tone = Tone.BRAND
        )
        priorities.forEach { item ->
            ListRow(
                title = stringResource(item.titleRes),
                subtitle = stringResource(item.descRes),
                icon = item.icon,
                tone = item.tone,
                variant = LedgeCardVariant.RAISED,
                onClick = item.onClick
            )
        }
    }
}

/**
 * Horizontal Jump-to-Age chip strip rendered above the Story Feed when life exceeds 40 years.
 */
@Composable
internal fun JumpToAgeChipRow(
    jumpAges: ImmutableList<Int>,
    selectedAge: Int?,
    onSelectAge: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (jumpAges.isEmpty()) return
    val tokens = MaishaKitTheme.tokens
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = stringResource(R.string.life_jump_to_age_label),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.inkSecondary
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            jumpAges.forEach { targetAge ->
                val label = stringResource(R.string.format_age, targetAge)
                TagChip(
                    label = label,
                    tone = Tone.BRAND,
                    selected = selectedAge == targetAge,
                    onClick = { onSelectAge(targetAge) },
                    contentDescription = label
                )
            }
        }
    }
}

/**
 * Sticky top cap for each Year Chapter card inside the Story Feed `LazyColumn`.
 * Renders gold milestone treatment when any entry in that year is a milestone.
 */
@Composable
internal fun YearChapterHeader(
    age: Int,
    entryCount: Int,
    hasMilestone: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val topShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    val headerBg = if (hasMilestone) {
        lerp(tokens.surface, tokens.warm.container, 0.75f)
    } else {
        tokens.surfaceElevated
    }
    val borderColor = if (hasMilestone) tokens.warm.border else tokens.hairline
    val milestoneCd = if (hasMilestone) stringResource(R.string.life_milestone_year_cd, age) else stringResource(R.string.format_age, age)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(tokens.canvas)
            .padding(top = 4.dp)
            .clip(topShape)
            .background(headerBg)
            .drawBehind {
                val strokePx = 1.dp.toPx()
                drawLine(borderColor, Offset(0f, strokePx / 2f), Offset(size.width, strokePx / 2f), strokePx)
                drawLine(borderColor, Offset(strokePx / 2f, 0f), Offset(strokePx / 2f, size.height), strokePx)
                drawLine(borderColor, Offset(size.width - strokePx / 2f, 0f), Offset(size.width - strokePx / 2f, size.height), strokePx)
            }
            .semantics(mergeDescendants = true) {
                heading()
                contentDescription = milestoneCd
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StatusPill(
                label = stringResource(R.string.format_age, age),
                tone = if (hasMilestone) Tone.WARM else Tone.BRAND,
                leadingIcon = if (hasMilestone) AppIcons.Achievements else AppIcons.Sunrise
            )
            if (hasMilestone) {
                StatusPill(
                    label = stringResource(R.string.life_milestone_chip),
                    tone = Tone.WARM
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = pluralStringResource(R.plurals.life_year_events_count, entryCount, entryCount),
                style = TabularFigures,
                fontSize = 10.5.sp,
                color = if (hasMilestone) tokens.warm.onContainer else tokens.inkSecondary,
                maxLines = 1
            )
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = if (hasMilestone) tokens.warm.border.copy(alpha = 0.7f) else tokens.hairline
        )
    }
}

/**
 * Individual story bubble inside a Year Chapter card.
 * Features a 34dp category icon medallion, story copy, semantic [DeltaChip]s, and gold
 * treatment when the entry is a life milestone. Draws seamless side chapter borders and
 * closes the chapter card on the final entry (`isLastInYear == true`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun YearStoryBubbleRow(
    entry: LifeYearLogItem,
    yearHasMilestone: Boolean,
    isLastInYear: Boolean,
    modifier: Modifier = Modifier,
    age: Int = 0
) {
    val tokens = MaishaKitTheme.tokens
    val category = remember(entry.text, entry.category, entry.tone) {
        resolveLifeStoryCategory(entry)
    }
    val categoryLabel = stringResource(category.labelRes)
    val deltaSummary = remember(entry.deltaTokens) {
        entry.deltaTokens.joinToString(", ") { it.text }
    }
    val bubbleCd = if (deltaSummary.isNotBlank()) {
        stringResource(R.string.life_feed_bubble_delta_cd_fmt, age, categoryLabel, entry.text, deltaSummary)
    } else {
        stringResource(R.string.life_feed_bubble_cd_fmt, age, categoryLabel, entry.text)
    }
    val isMilestoneEntry = category == LifeStoryCategory.MILESTONE
    val chapterBorder = if (yearHasMilestone) tokens.warm.border else tokens.hairline
    val chapterBg = if (yearHasMilestone) {
        lerp(tokens.surface, tokens.warm.container, 0.25f)
    } else {
        tokens.surface
    }
    val bubbleTone = if (isMilestoneEntry) Tone.WARM else category.tone
    val toneColors = tokens.resolve(bubbleTone)
    val bubbleBg = if (isMilestoneEntry) {
        tokens.warm.container
    } else {
        tokens.surfaceElevated.copy(alpha = 0.72f)
    }
    val bubbleBorder = if (isMilestoneEntry) tokens.warm.border else tokens.hairline.copy(alpha = 0.75f)
    val bottomShape = if (isLastInYear) {
        RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
    } else {
        RoundedCornerShape(0.dp)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = if (isLastInYear) 8.dp else 0.dp)
            .clip(bottomShape)
            .background(chapterBg)
            .drawBehind {
                val strokePx = 1.dp.toPx()
                drawLine(chapterBorder, Offset(strokePx / 2f, 0f), Offset(strokePx / 2f, size.height), strokePx)
                drawLine(chapterBorder, Offset(size.width - strokePx / 2f, 0f), Offset(size.width - strokePx / 2f, size.height), strokePx)
                if (isLastInYear) {
                    drawLine(
                        chapterBorder,
                        Offset(0f, size.height - strokePx / 2f),
                        Offset(size.width, size.height - strokePx / 2f),
                        strokePx
                    )
                }
            }
            .padding(
                start = 10.dp,
                end = 10.dp,
                top = 6.dp,
                bottom = if (isLastInYear) 10.dp else 4.dp
            )
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = bubbleBg,
            border = BorderStroke(1.dp, bubbleBorder),
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {
                    contentDescription = bubbleCd
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(toneColors.container)
                        .border(1.dp, toneColors.border, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = stringResource(category.labelRes),
                        tint = toneColors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = categoryLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = toneColors.onContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = entry.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.inkPrimary,
                        lineHeight = 19.sp
                    )

                    if (entry.deltaTokens.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            entry.deltaTokens.forEach { token ->
                                DeltaChip(
                                    delta = if (token.isPositive) 1 else -1,
                                    formattedDelta = token.text
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
