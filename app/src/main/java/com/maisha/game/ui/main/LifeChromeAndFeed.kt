package com.maisha.game.ui.main

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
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
import com.maisha.game.ui.theme.icons.rounded.PhoneAndroid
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
import com.maisha.game.ui.avatar.resolveCharacterOutfitStyle
import com.maisha.game.ui.components.CountryFlag
import com.maisha.game.ui.components.FloatingStatDeltaPill
import com.maisha.game.ui.components.LifeArchetypeStrings
import com.maisha.game.ui.components.MainTab
import com.maisha.game.ui.components.PersonAvatar
import com.maisha.game.ui.components.StageBackdropCanvas
import com.maisha.game.ui.components.StatDeltaEvent
import com.maisha.game.ui.components.StatType
import com.maisha.game.ui.components.WorldUiHelper
import com.maisha.game.ui.components.heroAmbientPortraitTint
import com.maisha.game.ui.components.previousYearDeltaFor
import com.maisha.game.ui.components.resolveStageBackdrop
import com.maisha.game.ui.kit.DeltaChip
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.ListRow
import com.maisha.game.ui.kit.MiniStatOrb
import com.maisha.game.ui.kit.MoneyText
import com.maisha.game.ui.kit.RollingMoneyText
import com.maisha.game.ui.kit.SectionHeader
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import com.maisha.game.ui.kit.StatOrb
import com.maisha.game.ui.kit.StatOrbData
import com.maisha.game.ui.kit.StatOrbRow
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.celebration.MedalBadgeArt
import com.maisha.game.ui.celebration.MedalTier
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaSurface
import com.maisha.game.ui.theme.NavChromePalettes
import com.maisha.game.ui.theme.maishaSurface
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import com.maisha.game.ui.theme.MaishaMotion
import com.maisha.game.ui.theme.MedalPalettes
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
@OptIn(ExperimentalHazeMaterialsApi::class)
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
    simuBadgeCount: Int = 0,
    onOpenSimu: (() -> Unit)? = null,
    frameId: String? = null,
    scrollOffsetPx: Float = 0f,
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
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

    val scrollElevationRangePx = with(baseDensity) { 40.dp.toPx() }.coerceAtLeast(1f)
    val targetElevation = (scrollOffsetPx / scrollElevationRangePx).coerceIn(0f, 1f)
    val elevationFraction by animateFloatAsState(
        targetValue = if (lowTier) if (targetElevation >= 0.5f) 1f else 0f else targetElevation,
        animationSpec = if (reducedMotion || lowTier) {
            snap()
        } else {
            tween(durationMillis = MaishaMotion.DURATION_MICRO_MS, easing = MaishaMotion.EasingStandard)
        },
        label = "topBarScrollElevation"
    )
    val glossColor = if (tokens.isDark) NavChromePalettes.TopBarGlossDark else NavChromePalettes.TopBarGlossLight
    val glassSurfaceModifier = if (lowTier) {
        Modifier.background(containerBg)
    } else {
        Modifier
            .then(
                if (hazeState != null) {
                    Modifier.hazeEffect(
                        state = hazeState,
                        style = HazeMaterials.thin(containerColor = containerBg)
                    )
                } else {
                    Modifier
                }
            )
            .maishaSurface(
                recipe = MaishaSurface.GLASS,
                tone = if (incarcerated) Tone.DANGER else Tone.NEUTRAL,
                tokens = tokens,
                lowTier = false,
                cornerRadius = 0.dp,
                customBaseColor = containerBg.copy(alpha = 0.90f),
                borderColorOverride = Color.Transparent,
                includeOuterShadow = false
            )
            .drawWithCache {
                val glossBrush = Brush.linearGradient(
                    0.0f to glossColor,
                    0.42f to glossColor.copy(alpha = glossColor.alpha * 0.28f),
                    1.0f to Color.Transparent,
                    start = Offset(0f, 0f),
                    end = Offset(size.width * 0.72f, size.height)
                )
                onDrawBehind {
                    drawRect(brush = glossBrush)
                }
            }
    }

    var previousMoney by remember { mutableLongStateOf(character.stats.money.toLong()) }
    var previousAge by remember { mutableIntStateOf(character.age) }
    var lastSparkledDeltaId by remember { mutableLongStateOf(-1L) }
    val coinSparkleProgress = remember { Animatable(0f) }
    val hasPositiveDeltaEvent = cashDelta != null && cashDelta.delta > 0
    val sparkleKey = if (hasPositiveDeltaEvent) cashDelta!!.id else character.stats.money.toLong()
    LaunchedEffect(sparkleKey, character.age, reducedMotion, lowTier) {
        val currentCash = character.stats.money.toLong()
        val sameAgeIncrease = character.age == previousAge && currentCash > previousMoney
        val explicitDeltaTrigger = hasPositiveDeltaEvent && cashDelta!!.id != lastSparkledDeltaId
        previousMoney = currentCash
        previousAge = character.age
        if (explicitDeltaTrigger) {
            lastSparkledDeltaId = cashDelta!!.id
        }
        if ((sameAgeIncrease || explicitDeltaTrigger) && !reducedMotion && !lowTier) {
            coinSparkleProgress.snapTo(0f)
            coinSparkleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = MaishaMotion.EasingEmphasized)
            )
        }
    }

    CompositionLocalProvider(LocalDensity provides topBarDensity) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                if (!lowTier) {
                    shadowElevation = elevationFraction * 7.dp.toPx()
                }
            }
            .then(glassSurfaceModifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .padding(horizontal = 6.dp, vertical = 3.dp)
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
                        frameId = frameId,
                        outfitStyle = resolveCharacterOutfitStyle(character),
                        countryCode = character.countryCode,
                        backgroundPlateId = character.avatarConfig.backgroundPlateId ?: frameId,
                        generationNumber = character.generationNumber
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
                    AnimatedContent(
                        targetState = showMiniOrbs,
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(snap()) togetherWith fadeOut(snap())
                            } else {
                                fadeIn(tween(durationMillis = 120, delayMillis = 60)) togetherWith
                                    fadeOut(tween(durationMillis = 60))
                            }
                        },
                        label = "topBarMiniOrbs",
                        modifier = Modifier.weight(1f)
                    ) { collapsed ->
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
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Cash chip -> FinancialBreakdownSheet (>= 48dp touch height)
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .widthIn(min = 48.dp, max = 132.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onExpandFinances)
                    .semantics(mergeDescendants = true) {
                        role = Role.Button
                        contentDescription = cashCd
                    },
                contentAlignment = Alignment.Center
            ) {
                val sparkleActive = coinSparkleProgress.value in 0.01f..0.99f
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tokens.positive.container,
                    border = BorderStroke(
                        width = if (sparkleActive) 1.5.dp else 1.dp,
                        color = if (sparkleActive) NavChromePalettes.CoinSparkleGold else tokens.positive.border
                    ),
                    modifier = Modifier.drawWithContent {
                        drawContent()
                        if (sparkleActive) {
                            drawCoinGainSparkles(
                                progress = coinSparkleProgress.value,
                                sparkleGold = NavChromePalettes.CoinSparkleGold,
                                sparkleHighlight = NavChromePalettes.CoinSparkleHighlight
                            )
                        }
                    }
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

            if (onOpenSimu != null && SimuHubHelper.isSimuAvailable(character)) {
                val simuCd = if (simuBadgeCount > 0) {
                    stringResource(R.string.simu_open_cd, simuBadgeCount)
                } else {
                    stringResource(R.string.simu_open_cd_empty)
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenSimu)
                        .testTag("simu_top_bar_button")
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            contentDescription = simuCd
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        tint = tokens.brand.accent,
                        modifier = Modifier.size(20.dp)
                    )
                    if (simuBadgeCount > 0) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 4.dp, end = 3.dp),
                            shape = CircleShape,
                            color = tokens.danger.accent
                        ) {
                            Text(
                                text = if (simuBadgeCount > 99) "99+" else simuBadgeCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 10.sp),
                                fontWeight = FontWeight.Black,
                                color = tokens.danger.onAccent,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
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
        HorizontalDivider(
            thickness = 1.dp,
            color = bottomBorder.copy(alpha = 0.35f + 0.65f * elevationFraction)
        )
    }
    }
}

private fun DrawScope.drawCoinGainSparkles(
    progress: Float,
    sparkleGold: Color,
    sparkleHighlight: Color
) {
    if (progress <= 0.01f || progress >= 0.99f) return
    val fade = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
    val centers = arrayOf(
        Offset(size.width * 0.16f, size.height * 0.22f - progress * 8f),
        Offset(size.width * 0.84f, size.height * 0.18f - progress * 10f),
        Offset(size.width * 0.48f, size.height * 0.08f - progress * 12f),
        Offset(size.width * 0.92f, size.height * 0.72f - progress * 6f)
    )
    for (i in centers.indices) {
        val c = centers[i]
        val r = (3.5f + (i % 2) * 1.5f) * (0.65f + 0.5f * fade)
        drawLine(
            color = sparkleGold.copy(alpha = fade * 0.92f),
            start = Offset(c.x - r, c.y),
            end = Offset(c.x + r, c.y),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = sparkleGold.copy(alpha = fade * 0.92f),
            start = Offset(c.x, c.y - r),
            end = Offset(c.x, c.y + r),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = sparkleHighlight.copy(alpha = fade),
            radius = r * 0.34f,
            center = c
        )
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
    onInspectStat: ((StatType) -> Unit)? = null,
    skipAgeUpAnimation: Boolean = false
): ImmutableList<StatOrbData> {
    val healthDelta = remember(pendingDeltas) { pendingDeltas.find { it.type == StatType.HEALTH }?.delta ?: 0 }
    val happyDelta = remember(pendingDeltas) { pendingDeltas.find { it.type == StatType.HAPPINESS }?.delta ?: 0 }
    val smartsDelta = remember(pendingDeltas) { pendingDeltas.find { it.type == StatType.SMARTS }?.delta ?: 0 }
    val looksDelta = remember(pendingDeltas) { pendingDeltas.find { it.type == StatType.LOOKS }?.delta ?: 0 }

    val healthPrevDelta = remember(character) { previousYearDeltaFor(character, StatType.HEALTH, character.stats.health) }
    val happyPrevDelta = remember(character) { previousYearDeltaFor(character, StatType.HAPPINESS, character.stats.happiness) }
    val smartsPrevDelta = remember(character) { previousYearDeltaFor(character, StatType.SMARTS, character.stats.smarts) }

    val list = ArrayList<StatOrbData>(5)
    list.add(
        StatOrbData(
            id = "health",
            label = stringResource(R.string.life_stat_short_health),
            value = character.stats.health,
            icon = AppIcons.Health,
            delta = healthDelta,
            previousYearDelta = healthPrevDelta,
            animateWave = true,
            onClick = { onInspectStat?.invoke(StatType.HEALTH) ?: onOrbClick() },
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
            previousYearDelta = happyPrevDelta,
            animateWave = true,
            onClick = { onInspectStat?.invoke(StatType.HAPPINESS) ?: onOrbClick() },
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
            previousYearDelta = smartsPrevDelta,
            animateWave = true,
            onClick = { onInspectStat?.invoke(StatType.SMARTS) ?: onOrbClick() },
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
            animateWave = true,
            onClick = { onInspectStat?.invoke(StatType.LOOKS) ?: onOrbClick() },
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
                animateWave = true,
                onClick = { onInspectStat?.invoke(StatType.ENERGY) ?: onOrbClick() },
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
                animateWave = true,
                onClick = { onInspectStat?.invoke(StatType.STRESS) ?: onOrbClick() },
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

@Composable
private fun HeroAgeRing(
    age: Int,
    incarcerated: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val ringTone = if (incarcerated) Tone.DANGER else Tone.WARM
    val ringColors = tokens.resolve(ringTone)
    val trackColor = tokens.hairline
    val fillFraction = (age.coerceIn(0, 100) / 100f).coerceAtLeast(0.05f)
    val cd = stringResource(R.string.hero_age_ring_cd, age)

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(tokens.surface.copy(alpha = 0.88f))
            .drawBehind {
                val strokeW = 3.dp.toPx()
                val inset = strokeW / 2f + 1.5.dp.toPx()
                val arcSize = Size(
                    (size.width - inset * 2f).coerceAtLeast(4f),
                    (size.height - inset * 2f).coerceAtLeast(4f)
                )
                val tl = Offset(inset, inset)
                val stroke = Stroke(width = strokeW, cap = StrokeCap.Round)
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = tl,
                    size = arcSize,
                    style = stroke
                )
                drawArc(
                    color = ringColors.accent,
                    startAngle = -90f,
                    sweepAngle = fillFraction * 360f,
                    useCenter = false,
                    topLeft = tl,
                    size = arcSize,
                    style = stroke
                )
            }
            .semantics { contentDescription = cd },
        contentAlignment = Alignment.Center
    ) {
        val baseDensity = LocalDensity.current
        val clampedDensity = remember(baseDensity) {
            Density(baseDensity.density, baseDensity.fontScale.coerceAtMost(1.25f))
        }
        CompositionLocalProvider(LocalDensity provides clampedDensity) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$age",
                    style = TabularFigures.copy(fontSize = 15.sp, lineHeight = 16.sp),
                    fontWeight = FontWeight.Black,
                    color = tokens.inkPrimary,
                    maxLines = 1
                )
                Text(
                    text = stringResource(R.string.hero_age_ring_label),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, lineHeight = 8.sp),
                    fontWeight = FontWeight.Bold,
                    color = ringColors.onContainer,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun NetWorthDeltaPill(
    character: Character,
    netWorth: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val prevSnapshot = remember(character.yearSnapshots, character.age) {
        character.yearSnapshots
            .filter { it.age < character.age }
            .maxByOrNull { it.age }
    }
    val pctChange = remember(netWorth, prevSnapshot) {
        val prev = prevSnapshot?.netWorth ?: return@remember null
        if (prev == 0) {
            if (netWorth > 0) 100 else if (netWorth < 0) -100 else 0
        } else {
            (((netWorth - prev).toDouble() / abs(prev).toDouble()) * 100.0).roundToInt().coerceIn(-999, 999)
        }
    }
    val pillTone = when {
        netWorth < 0 -> Tone.DANGER
        pctChange != null && pctChange < 0 -> Tone.WARNING
        else -> Tone.POSITIVE
    }
    val pillColors = tokens.resolve(pillTone)
    val formattedPct = pctChange?.let { pct ->
        val arrow = when {
            pct > 0 -> "\u25B2"
            pct < 0 -> "\u25BC"
            else -> "\u2022"
        }
        val sign = if (pct > 0) "+" else ""
        "$arrow$sign$pct%"
    }
    val formattedMoney = remember(netWorth, character.countryCode) {
        formatMoney(netWorth, character.countryCode)
    }
    val cd = if (formattedPct != null) {
        stringResource(R.string.hero_net_worth_pill_pct_cd, formattedMoney, formattedPct)
    } else {
        stringResource(R.string.hero_net_worth_pill_cd, formattedMoney)
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(99.dp))
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = cd
            },
        shape = RoundedCornerShape(99.dp),
        color = tokens.surface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, pillColors.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.hero_net_worth_label),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                fontWeight = FontWeight.SemiBold,
                color = tokens.inkSecondary,
                maxLines = 1
            )
            MoneyText(
                amount = netWorth,
                countryCode = character.countryCode,
                style = TabularFigures.copy(fontSize = 11.5.sp),
                fontWeight = FontWeight.Black,
                usePositiveColor = netWorth >= 0,
                enableSparkle = false,
                revealExactOnTap = false
            )
            if (formattedPct != null) {
                val pctColor = when {
                    (pctChange ?: 0) > 0 -> tokens.positive.accent
                    (pctChange ?: 0) < 0 -> tokens.danger.accent
                    else -> tokens.inkSecondary
                }
                Text(
                    text = formattedPct,
                    style = TabularFigures.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.Bold,
                    color = pctColor,
                    maxLines = 1
                )
            }
        }
    }
}

internal val COMPACT_HERO_MAX_HEIGHT = 178.dp

internal fun compactHeroMaxHeightForFontScale(fontScale: Float): Dp =
    if (fontScale >= 1.45f) 268.dp else COMPACT_HERO_MAX_HEIGHT

/**
 * Collapsing Hero Scene (`224.dp -> 0.dp`, expanding cleanly to `334.dp` at large font scales)
 * rendered directly above the compact Life feed inside a vertical [Column] so it never overlaps
 * or covers the feed on short `640.dp` viewports.
 */
@OptIn(ExperimentalLayoutApi::class)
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
    onExpandFinances: () -> Unit = {},
    onInspectStat: ((StatType) -> Unit)? = null,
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
        onInspectStat = onInspectStat,
        skipAgeUpAnimation = skipAgeUpAnimation
    )

    val fadeBg = tokens.canvas
    val isLargeScale = LocalDensity.current.fontScale >= 1.45f
    val maxHeroHeight = compactHeroMaxHeightForFontScale(LocalDensity.current.fontScale)
    val portraitAmbientTint = remember(
        stageType,
        character.countryCode,
        character.age,
        character.stats.health,
        tokens.isDark
    ) {
        heroAmbientPortraitTint(
            stageType = stageType,
            countryCode = character.countryCode,
            age = character.age,
            health = character.stats.health,
            darkTheme = tokens.isDark
        )
    }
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
                countryCode = character.countryCode,
                age = character.age,
                health = character.stats.health,
                scrollCollapseFraction = collapseFraction,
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
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                val heroAvatarOuter = if (isLargeScale) 58.dp else 68.dp
                val heroAvatarInner = if (isLargeScale) 54 else 64
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(heroAvatarOuter)
                            .drawBehind {
                                val ovalTop = size.height * 0.86f
                                drawOval(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color.Black.copy(alpha = if (tokens.isDark) 0.42f else 0.20f), Color.Transparent),
                                        center = Offset(size.width * 0.5f, ovalTop),
                                        radius = size.width * 0.52f
                                    ),
                                    topLeft = Offset(size.width * 0.06f, ovalTop - size.height * 0.08f),
                                    size = Size(size.width * 0.88f, size.height * 0.16f)
                                )
                            }
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenDossier)
                            .semantics(mergeDescendants = true) {
                                role = Role.Button
                                contentDescription = heroAvatarCd
                            }
                            .background(tokens.surface.copy(alpha = 0.85f))
                            .border(2.dp, stageAccent.accent, RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        val heroOutfitStyle = remember(
                            character,
                            character.age,
                            character.career.currentJob,
                            character.education.stage,
                            character.family,
                            character.criminalRecord.currentlyIncarcerated,
                            character.avatarConfig.outfitPresetId
                        ) { resolveCharacterOutfitStyle(character) }
                        var statReactionNonce by remember { mutableIntStateOf(0) }
                        var statReactionPositive by remember { mutableStateOf<Boolean?>(null) }
                        LaunchedEffect(pendingDeltas) {
                            if (pendingDeltas.isNotEmpty()) {
                                val deltaSum = pendingDeltas.sumOf { it.delta }
                                if (deltaSum != 0) {
                                    statReactionPositive = deltaSum > 0
                                    statReactionNonce++
                                }
                            }
                        }
                        PersonAvatar(
                            avatarConfig = character.avatarConfig,
                            size = heroAvatarInner,
                            age = character.age,
                            expression = expression,
                            forPlayerCharacter = true,
                            useCachedBitmap = false,
                            hideFromAccessibility = true,
                            seed = "${character.gender.name}-${character.name}",
                            frameId = frameId,
                            ambientTint = portraitAmbientTint,
                            outfitStyle = heroOutfitStyle,
                            countryCode = character.countryCode,
                            backgroundPlateId = character.avatarConfig.backgroundPlateId ?: frameId,
                            generationNumber = character.generationNumber,
                            animateHero = true,
                            statReactionNonce = statReactionNonce,
                            statReactionPositive = statReactionPositive
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StatusPill(
                                label = stringResource(R.string.life_hero_chapter_fmt, occupationText),
                                tone = if (incarcerated) Tone.DANGER else Tone.WARM,
                                leadingIcon = if (incarcerated) AppIcons.Lock else AppIcons.Sunrise
                            )
                            NetWorthDeltaPill(
                                character = character,
                                netWorth = netWorth,
                                onClick = onExpandFinances
                            )
                        }
                        Text(
                            text = displayChapterTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = tokens.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    HeroAgeRing(
                        age = character.age,
                        incarcerated = incarcerated
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.canvas.copy(alpha = if (useGlass) 0.72f else 0.90f))
                ) {
                    StatOrbRow(
                        items = orbItems,
                        orbSize = 40.dp,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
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
    onInspectStat: ((StatType) -> Unit)? = null,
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
        onInspectStat = onInspectStat,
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
        val wideAmbientTint = remember(
            stageType,
            character.countryCode,
            character.age,
            character.stats.health,
            tokens.isDark
        ) {
            heroAmbientPortraitTint(
                stageType = stageType,
                countryCode = character.countryCode,
                age = character.age,
                health = character.stats.health,
                darkTheme = tokens.isDark
            )
        }
        StageBackdropCanvas(
            stageType = stageType,
            countryCode = character.countryCode,
            age = character.age,
            health = character.stats.health,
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
                    frameId = frameId,
                    ambientTint = wideAmbientTint,
                    outfitStyle = resolveCharacterOutfitStyle(character),
                    countryCode = character.countryCode,
                    backgroundPlateId = character.avatarConfig.backgroundPlateId ?: frameId,
                    generationNumber = character.generationNumber,
                    animateHero = true
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroAgeRing(
                        age = character.age,
                        incarcerated = incarcerated
                    )
                    StatusPill(
                        label = stringResource(R.string.life_hero_chapter_fmt, occupationText),
                        tone = if (incarcerated) Tone.DANGER else Tone.WARM,
                        leadingIcon = if (incarcerated) AppIcons.Lock else AppIcons.Sunrise
                    )
                }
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
                            previousYearDelta = item.previousYearDelta,
                            invertPolarity = item.invertPolarity,
                            size = 46.dp,
                            animateWave = item.animateWave,
                            onClick = item.onClick,
                            floatingDeltaOverlay = item.floatingDeltaOverlay,
                            modifier = Modifier.widthIn(min = 66.dp)
                        )
                    }
                }
            }

            NetWorthDeltaPill(
                character = character,
                netWorth = animatedNetWorth,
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
        variant = LedgeCardVariant.FLAT,
        tone = Tone.WARM,
        hasLedge = false,
        contentPadding = PaddingValues(12.dp)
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
        YearRecapBuilder.FactType.VISA_TICK -> pluralStringResource(R.plurals.year_recap_visa_tick, currentVal, currentVal)
        YearRecapBuilder.FactType.CULTURE_SHOCK -> stringResource(R.string.year_recap_culture_shock)
        YearRecapBuilder.FactType.ILLNESS -> stringResource(R.string.year_recap_illness)
        YearRecapBuilder.FactType.PROMOTION -> stringResource(R.string.year_recap_promotion)
        YearRecapBuilder.FactType.QUEST_STREAK -> pluralStringResource(R.plurals.year_recap_quest_streak, currentVal, currentVal)
        YearRecapBuilder.FactType.QUESTS_DONE -> pluralStringResource(R.plurals.year_recap_quests_done, currentVal, currentVal)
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
        verticalArrangement = Arrangement.spacedBy(2.dp)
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
                variant = LedgeCardVariant.FLAT,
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
        tokens.warm.container.copy(alpha = 0.65f)
    } else {
        Color.Transparent
    }
    val bubbleBorder = if (isMilestoneEntry) tokens.warm.border else Color.Transparent
    val bottomShape = if (isLastInYear) {
        RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
    } else {
        RoundedCornerShape(0.dp)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = if (isLastInYear) 6.dp else 0.dp)
            .clip(bottomShape)
            .background(chapterBg)
            .drawBehind {
                val strokePx = 1.dp.toPx()
                drawLine(chapterBorder.copy(alpha = 0.45f), Offset(strokePx / 2f, 0f), Offset(strokePx / 2f, size.height), strokePx)
                drawLine(chapterBorder.copy(alpha = 0.45f), Offset(size.width - strokePx / 2f, 0f), Offset(size.width - strokePx / 2f, size.height), strokePx)
                if (isLastInYear) {
                    drawLine(
                        chapterBorder.copy(alpha = 0.65f),
                        Offset(0f, size.height - strokePx / 2f),
                        Offset(size.width, size.height - strokePx / 2f),
                        strokePx
                    )
                }
            }
            .padding(
                start = 8.dp,
                end = 8.dp,
                top = 4.dp,
                bottom = if (isLastInYear) 8.dp else 2.dp
            )
    ) {
        val skipMotion = LocalReducedMotion.current || LocalPerformanceTier.current == PerformanceTier.LOW
        val foilShimmer = remember(entry.text, age, isMilestoneEntry, skipMotion) {
            androidx.compose.animation.core.Animatable(if (isMilestoneEntry && !skipMotion) 0f else 1f)
        }
        LaunchedEffect(entry.text, age, isMilestoneEntry, skipMotion) {
            if (isMilestoneEntry && !skipMotion) {
                foilShimmer.snapTo(0f)
                foilShimmer.animateTo(
                    1f,
                    androidx.compose.animation.core.tween(
                        durationMillis = 760,
                        easing = androidx.compose.animation.core.FastOutSlowInEasing
                    )
                )
            } else {
                foilShimmer.snapTo(1f)
            }
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = bubbleBg,
            border = if (isMilestoneEntry) BorderStroke(1.2.dp, bubbleBorder) else null,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isMilestoneEntry) {
                        Modifier
                            .testTag("feed_milestone_foil_card")
                            .drawWithCache {
                                val cornerSheen = Brush.linearGradient(
                                    colors = listOf(
                                        MedalPalettes.FoilGoldEdge.copy(alpha = 0.14f),
                                        Color.Transparent
                                    ),
                                    start = Offset.Zero,
                                    end = Offset(size.width * 0.45f, size.height * 0.65f)
                                )
                                val sweepBrush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        MedalPalettes.FoilGoldCore.copy(alpha = 0.46f),
                                        Color.Transparent
                                    ),
                                    start = Offset.Zero,
                                    end = Offset(size.width * 0.28f, size.height * 0.5f)
                                )
                                onDrawWithContent {
                                    drawContent()
                                    drawRect(brush = cornerSheen)
                                    val t = foilShimmer.value
                                    if (!skipMotion && t > 0.01f && t < 0.99f) {
                                        val sweepX = -size.width * 0.25f + t * size.width * 1.5f
                                        drawRect(
                                            brush = sweepBrush,
                                            topLeft = Offset(sweepX, 0f),
                                            size = androidx.compose.ui.geometry.Size(size.width * 0.34f, size.height)
                                        )
                                    }
                                }
                            }
                    } else {
                        Modifier
                    }
                )
                .semantics(mergeDescendants = true) {
                    contentDescription = bubbleCd
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isMilestoneEntry) {
                    MedalBadgeArt(
                        tier = MedalTier.GOLD,
                        unlocked = true,
                        categoryIcon = category.icon,
                        playRevealShine = !skipMotion,
                        size = 36.dp
                    )
                } else {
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
        if (!isLastInYear && !isMilestoneEntry) {
            HorizontalDivider(
                thickness = 0.75.dp,
                color = tokens.hairline.copy(alpha = 0.45f),
                modifier = Modifier.padding(start = 46.dp, top = 2.dp)
            )
        }
    }
}
