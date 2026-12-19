// app/src/main/java/com/maisha/game/ui/components/BottomNav.kt
package com.maisha.game.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import com.maisha.game.data.model.Character
import com.maisha.game.domain.YearQuest
import com.maisha.game.domain.YearQuestProgress
import com.maisha.game.feedback.GameFeedbackEvent
import com.maisha.game.performance.PerformanceTier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.traversalIndex
import com.maisha.game.ui.kit.kitSwitchFocusTarget
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.feedback.HapticType
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaMotion
import com.maisha.game.ui.theme.NavChromePalettes
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.icons.rounded.AccountBalanceWallet
import com.maisha.game.ui.theme.icons.rounded.Explore
import com.maisha.game.ui.theme.icons.rounded.Groups
import com.maisha.game.ui.theme.icons.rounded.Work
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf

enum class MainTab {
    LIFE,
    CAREER,
    ASSETS,
    FAMILY,
    ACTIONS
}

/**
 * Snapshot backing the segmented **Year Ring** around the center Age Up button: combines
 * completed yearly quests (`yearQuestProgress` / `activeYearQuests`), distinct relationship
 * interaction types (`Person.interactedTypesThisYear`), and stage-relevant yearly actions.
 */
@Immutable
data class YearRingProgress(
    val completedSegments: Int,
    val totalSegments: Int,
    val questsCompleted: Int,
    val questsTotal: Int,
    val interactionsCompleted: Int,
    val interactionsTotal: Int,
    val yearlyActionsCompleted: Int,
    val yearlyActionsTotal: Int
) {
    val fraction: Float
        get() = if (totalSegments <= 0) 0f else (completedSegments.toFloat() / totalSegments).coerceIn(0f, 1f)
}

fun computeYearRingProgress(
    character: Character,
    yearQuests: List<YearQuest> = character.activeYearQuests,
    yearQuestProgress: List<YearQuestProgress> = emptyList()
): YearRingProgress {
    val activeQuests = character.activeYearQuests.ifEmpty { yearQuests }
    val questsTotal = activeQuests.size
    val questsCompleted = if (yearQuestProgress.isNotEmpty()) {
        yearQuestProgress.count { it.completed }.coerceIn(0, questsTotal)
    } else {
        character.questsCompletedThisYear.coerceIn(0, questsTotal)
    }

    val livingFamily = character.family.filter { it.alive }
    val distinctInteractionTypes = livingFamily
        .flatMap { it.interactedTypesThisYear }
        .distinct()
        .size
    val interactionsTotal = if (livingFamily.isNotEmpty()) {
        if (character.age < 6) 2 else 3
    } else {
        0
    }
    val interactionsCompleted = distinctInteractionTypes.coerceIn(0, interactionsTotal)

    var yearlyActionsTotal = 0
    var yearlyActionsCompleted = 0
    if (character.age >= 5) {
        yearlyActionsTotal++
        val studyOrCareerDone = character.career.sideHustleDoneThisYear ||
            character.career.officeWorkActionDoneThisYear ||
            character.career.kissUpDoneThisYear ||
            character.career.askPromotionDoneThisYear ||
            character.career.networkColleagueDoneThisYear ||
            character.career.partTimeWorkedThisYear ||
            character.career.talentGigDoneThisYear ||
            character.career.workEffortThisYear != null ||
            character.businesses.any { it.actionDoneThisYear } ||
            character.education.academicActionDoneThisYear ||
            character.education.socialActionDoneThisYear ||
            character.education.clubActivityDoneThisYear ||
            character.education.examPrepDoneThisYear ||
            character.education.aptitudeExploredThisYear ||
            character.education.passionPracticedThisYear ||
            character.education.nightSchoolAttendedThisYear ||
            character.education.campusJobDoneThisYear ||
            character.criminalRecord.prisonJobDoneThisYear
        if (studyOrCareerDone) yearlyActionsCompleted++
    }
    if (character.age >= 4) {
        yearlyActionsTotal++
        val lifeWellnessOrAssetDone = character.lifestyle.socializedThisYear ||
            character.skillShowcaseDoneThisYear ||
            character.socialMedia.postDoneThisYear ||
            character.socialMedia.brandDealDoneThisYear ||
            character.socialMedia.collabDoneThisYear ||
            character.socialEcosystem.socialActionDoneThisYear ||
            character.doubleLife.activeSecret?.actionDoneThisYear == true ||
            character.pets.any { it.playedThisYear || it.caredThisYear } ||
            character.assets.any { it.servicedThisYear } ||
            character.career.gymTrainedThisYear ||
            character.career.musicTrainedThisYear ||
            character.politics.campaignedThisYear ||
            character.politics.politicalActionDoneThisYear ||
            character.criminalRecord.crimeAttemptsThisYear > 0
        if (lifeWellnessOrAssetDone) yearlyActionsCompleted++
    }
    if (questsTotal + interactionsTotal + yearlyActionsTotal == 0) {
        yearlyActionsTotal = 1
    }

    val totalSegments = (questsTotal + interactionsTotal + yearlyActionsTotal).coerceAtLeast(1)
    val completedSegments = (questsCompleted + interactionsCompleted + yearlyActionsCompleted)
        .coerceIn(0, totalSegments)

    return YearRingProgress(
        completedSegments = completedSegments,
        totalSegments = totalSegments,
        questsCompleted = questsCompleted,
        questsTotal = questsTotal,
        interactionsCompleted = interactionsCompleted,
        interactionsTotal = interactionsTotal,
        yearlyActionsCompleted = yearlyActionsCompleted,
        yearlyActionsTotal = yearlyActionsTotal
    )
}

private inline fun buildOutlineNavIcon(
    name: String,
    strokeWidth: Float = 1.85f,
    crossinline block: PathBuilder.() -> Unit
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = strokeWidth,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round
    ) {
        block()
    }
}.build()

private val NavOutlineLife: ImageVector by lazy {
    buildOutlineNavIcon("NavOutlineLife") {
        moveTo(12f, 20f)
        curveToRelative(-4.2f, -3.2f, -7.5f, -6.2f, -7.5f, -10.2f)
        curveTo(4.5f, 6.8f, 6.9f, 4.8f, 9.4f, 4.8f)
        curveToRelative(1.2f, 0f, 2.1f, 0.7f, 2.6f, 1.7f)
        curveToRelative(0.5f, -1f, 1.4f, -1.7f, 2.6f, -1.7f)
        curveToRelative(2.5f, 0f, 4.9f, 2f, 4.9f, 5f)
        curveTo(19.5f, 13.8f, 16.2f, 16.8f, 12f, 20f)
        close()
    }
}

private val NavOutlineCareer: ImageVector by lazy {
    buildOutlineNavIcon("NavOutlineCareer") {
        moveTo(3.5f, 8.5f)
        curveTo(3.5f, 7.4f, 4.4f, 6.5f, 5.5f, 6.5f)
        lineTo(18.5f, 6.5f)
        curveTo(19.6f, 6.5f, 20.5f, 7.4f, 20.5f, 8.5f)
        lineTo(20.5f, 18f)
        curveTo(20.5f, 19.1f, 19.6f, 20f, 18.5f, 20f)
        lineTo(5.5f, 20f)
        curveTo(4.4f, 20f, 3.5f, 19.1f, 3.5f, 18f)
        close()
        moveTo(9f, 6.5f)
        lineTo(9f, 4.8f)
        curveTo(9f, 4.1f, 9.6f, 3.5f, 10.3f, 3.5f)
        lineTo(13.7f, 3.5f)
        curveTo(14.4f, 3.5f, 15f, 4.1f, 15f, 4.8f)
        lineTo(15f, 6.5f)
        moveTo(3.5f, 12.2f)
        lineTo(20.5f, 12.2f)
    }
}

private val NavOutlineAssets: ImageVector by lazy {
    buildOutlineNavIcon("NavOutlineAssets") {
        moveTo(4f, 7f)
        lineTo(18.5f, 7f)
        curveTo(19.6f, 7f, 20.5f, 7.9f, 20.5f, 9f)
        lineTo(20.5f, 18f)
        curveTo(20.5f, 19.1f, 19.6f, 20f, 18.5f, 20f)
        lineTo(5.5f, 20f)
        curveTo(4.4f, 20f, 3.5f, 19.1f, 3.5f, 18f)
        lineTo(3.5f, 7.5f)
        curveTo(3.5f, 5.8f, 4.8f, 4.5f, 6.5f, 4.5f)
        lineTo(17.5f, 4.5f)
        moveTo(15.5f, 12.5f)
        lineTo(20.5f, 12.5f)
        lineTo(20.5f, 15.5f)
        lineTo(15.5f, 15.5f)
        curveTo(14.7f, 15.5f, 14f, 14.8f, 14f, 14f)
        curveTo(14f, 13.2f, 14.7f, 12.5f, 15.5f, 12.5f)
        close()
    }
}

private val NavOutlineFamily: ImageVector by lazy {
    buildOutlineNavIcon("NavOutlineFamily") {
        // Primary person head + shoulders
        moveTo(9.5f, 6f)
        arcTo(2.7f, 2.7f, 0f, true, true, 9.5f, 11.4f)
        arcTo(2.7f, 2.7f, 0f, true, true, 9.5f, 6f)
        close()
        moveTo(4f, 19f)
        curveTo(4f, 15.8f, 6.4f, 14f, 9.5f, 14f)
        curveTo(12.6f, 14f, 15f, 15.8f, 15f, 19f)
        // Secondary person head + shoulder
        moveTo(16.2f, 7.2f)
        arcTo(2.2f, 2.2f, 0f, true, true, 16.2f, 11.6f)
        arcTo(2.2f, 2.2f, 0f, true, true, 16.2f, 7.2f)
        close()
        moveTo(16.2f, 14.2f)
        curveTo(18.4f, 14.4f, 20f, 16f, 20f, 18.8f)
    }
}

private val NavOutlineActions: ImageVector by lazy {
    buildOutlineNavIcon("NavOutlineActions") {
        moveTo(12f, 3f)
        arcTo(9f, 9f, 0f, true, true, 12f, 21f)
        arcTo(9f, 9f, 0f, true, true, 12f, 3f)
        close()
        moveTo(15.2f, 8.8f)
        lineTo(13.2f, 13.2f)
        lineTo(8.8f, 15.2f)
        lineTo(10.8f, 10.8f)
        close()
    }
}

internal fun outlineNavIconFor(tab: MainTab): ImageVector = when (tab) {
    MainTab.LIFE -> NavOutlineLife
    MainTab.CAREER -> NavOutlineCareer
    MainTab.ASSETS -> NavOutlineAssets
    MainTab.FAMILY -> NavOutlineFamily
    MainTab.ACTIONS -> NavOutlineActions
}

/**
 * Morphs cleanly from crisp outlined tab vector when inactive to filled duotone vector with a
 * subtle spring bounce upon selection. Respects [LocalReducedMotion] and [PerformanceTier.LOW].
 */
@Composable
internal fun MorphingNavTabIcon(
    tab: MainTab,
    filledIcon: ImageVector,
    selected: Boolean,
    iconTint: Color,
    duotoneAccent: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    val reducedMotion = LocalReducedMotion.current
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    val staticMode = reducedMotion || lowTier
    val outlineIcon = remember(tab) { outlineNavIconFor(tab) }

    val morphProgress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (staticMode) {
            snap()
        } else {
            tween(MaishaMotion.DURATION_FAST_MS, easing = MaishaMotion.EasingStandard)
        },
        label = "navIconMorph"
    )
    val bounceScale = remember { Animatable(1f) }
    LaunchedEffect(selected, staticMode) {
        if (selected && !staticMode) {
            bounceScale.snapTo(0.86f)
            bounceScale.animateTo(
                targetValue = 1.18f,
                animationSpec = tween(durationMillis = 120, easing = MaishaMotion.EasingEmphasized)
            )
            bounceScale.animateTo(
                targetValue = 1f,
                animationSpec = MaishaMotion.springSpec(
                    reducedMotion = false,
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        } else {
            bounceScale.snapTo(1f)
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = bounceScale.value
                scaleY = bounceScale.value
            },
        contentAlignment = Alignment.Center
    ) {
        if (morphProgress > 0.01f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val r = this.size.minDimension * (0.42f * morphProgress)
                drawCircle(
                    color = duotoneAccent.copy(alpha = 0.22f * morphProgress),
                    radius = r,
                    center = Offset(this.size.width * 0.56f, this.size.height * 0.44f)
                )
            }
        }
        if (morphProgress < 0.99f) {
            Icon(
                imageVector = outlineIcon,
                contentDescription = null,
                tint = iconTint.copy(alpha = 1f - morphProgress),
                modifier = Modifier.matchParentSize()
            )
        }
        if (morphProgress > 0.01f) {
            Icon(
                imageVector = filledIcon,
                contentDescription = null,
                tint = iconTint.copy(alpha = morphProgress),
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        val s = 0.84f + 0.16f * morphProgress
                        scaleX = s
                        scaleY = s
                    }
            )
        }
    }
}

/**
 * Resolves semantic [Tone] tinting for each primary destination tab.
 */
internal fun MainTab.semanticTone(): Tone = when (this) {
    MainTab.LIFE -> Tone.POSITIVE
    MainTab.CAREER -> Tone.INFO
    MainTab.ASSETS -> Tone.WARNING
    MainTab.FAMILY -> Tone.DANGER
    MainTab.ACTIONS -> Tone.BRAND
}

/**
 * High-craft 4-tab docked action bar (`Career`, `Assets`, raised center `Age X`, `People`, `Actions`).
 * Uses warm-sunrise `MaishaKitTheme.tokens` for light/dark parity, supports actionable dot/count
 * badges derived from character state, and lets tapping an active tab return to [MainTab.LIFE].
 */
@Composable
fun ActionDockWithCenterAge(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    onAgeUp: () -> Unit,
    ageUpEnabled: Boolean,
    isAgingUp: Boolean,
    currentAge: Int,
    disabledTabs: ImmutableSet<MainTab> = persistentSetOf(),
    tabBadges: ImmutableMap<MainTab, Int> = persistentMapOf(),
    showTopBorder: Boolean = true,
    containerColor: Color? = null,
    yearCompletedSegments: Int = 0,
    yearTotalSegments: Int = 0,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val resolvedContainer = containerColor ?: tokens.surface
    val reducedMotion = LocalReducedMotion.current
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    val staticMotion = reducedMotion || lowTier
    val tabBounds = remember { mutableStateMapOf<MainTab, Rect>() }
    var lastSideTab by remember { mutableStateOf<MainTab?>(null) }
    val selectedBounds = tabBounds[selectedTab]
    val hasSelectedSideTab = selectedTab != MainTab.LIFE && selectedBounds != null
    val hadSideSelected = lastSideTab != null
    LaunchedEffect(selectedTab) {
        lastSideTab = if (selectedTab == MainTab.LIFE) null else selectedTab
    }
    val targetCenter = selectedBounds?.center?.x ?: 0f
    val targetWidth = selectedBounds?.width?.coerceAtLeast(1f) ?: 0f

    val animCenter by animateFloatAsState(
        targetValue = targetCenter,
        animationSpec = if (!hadSideSelected || staticMotion) {
            snap()
        } else {
            MaishaMotion.springSpec(
                reducedMotion = false,
                dampingRatio = 0.72f,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "dockIndicatorX"
    )
    val animWidth by animateFloatAsState(
        targetValue = targetWidth,
        animationSpec = if (!hadSideSelected || staticMotion) {
            snap()
        } else {
            MaishaMotion.springSpec(
                reducedMotion = false,
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "dockIndicatorWidth"
    )
    val indicatorAlpha by animateFloatAsState(
        targetValue = if (hasSelectedSideTab) 1f else 0f,
        animationSpec = if (staticMotion) snap() else tween(MaishaMotion.DURATION_FAST_MS),
        label = "dockIndicatorAlpha"
    )
    val selectedToneColors = tokens.resolve(selectedTab.semanticTone())

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            color = resolvedContainer,
            tonalElevation = if (resolvedContainer == Color.Transparent) 0.dp else 4.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (showTopBorder) {
                    HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                }
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .navigationBarsPadding()
                )
            }
        }

        val baseDensity = LocalDensity.current
        val dockDensity = remember(baseDensity) {
            Density(
                density = baseDensity.density,
                fontScale = baseDensity.fontScale.coerceAtMost(1.28f)
            )
        }
        CompositionLocalProvider(LocalDensity provides dockDensity) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .drawBehind {
                        val refBounds = selectedBounds ?: tabBounds.values.firstOrNull()
                        if (indicatorAlpha <= 0.01f || animWidth <= 1f || refBounds == null || selectedTab == MainTab.LIFE) {
                            return@drawBehind
                        }
                        val travel = abs(targetCenter - animCenter)
                        val stretch = if (staticMotion) 0f else (travel / 180f).coerceIn(0f, 0.26f)
                        val pillW = animWidth * (1f + stretch)
                        val baseH = refBounds.height.coerceAtLeast(44.dp.toPx())
                        val pillH = baseH * (1f - stretch * 0.12f)
                        val left = (animCenter - pillW * 0.5f).coerceIn(0f, (size.width - pillW).coerceAtLeast(0f))
                        val top = refBounds.bottom - pillH
                        val radiusPx = 14.dp.toPx()

                        drawRoundRect(
                            color = selectedToneColors.container.copy(alpha = 0.94f * indicatorAlpha),
                            topLeft = Offset(left, top),
                            size = Size(pillW, pillH),
                            cornerRadius = CornerRadius(radiusPx, radiusPx)
                        )
                        drawRoundRect(
                            color = selectedToneColors.accent.copy(alpha = 0.88f * indicatorAlpha),
                            topLeft = Offset(left, top),
                            size = Size(pillW, pillH),
                            cornerRadius = CornerRadius(radiusPx, radiusPx),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                    .semantics { isTraversalGroup = true },
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
            val onSelectCareer = remember(selectedTab, onTabSelected) {
                {
                    if (selectedTab == MainTab.CAREER) onTabSelected(MainTab.LIFE)
                    else onTabSelected(MainTab.CAREER)
                }
            }
            DockActionTab(
                tab = MainTab.CAREER,
                label = stringResource(R.string.nav_career),
                icon = Icons.Rounded.Work,
                selected = selectedTab == MainTab.CAREER,
                disabled = MainTab.CAREER in disabledTabs,
                badgeCount = tabBadges[MainTab.CAREER] ?: 0,
                onSelect = onSelectCareer,
                modifier = Modifier
                    .weight(1f)
                    .onGloballyPositioned { coords ->
                        tabBounds[MainTab.CAREER] = coords.boundsInParent()
                    }
            )

            val onSelectAssets = remember(selectedTab, onTabSelected) {
                {
                    if (selectedTab == MainTab.ASSETS) onTabSelected(MainTab.LIFE)
                    else onTabSelected(MainTab.ASSETS)
                }
            }
            DockActionTab(
                tab = MainTab.ASSETS,
                label = stringResource(R.string.nav_assets),
                icon = Icons.Rounded.AccountBalanceWallet,
                selected = selectedTab == MainTab.ASSETS,
                disabled = MainTab.ASSETS in disabledTabs,
                badgeCount = tabBadges[MainTab.ASSETS] ?: 0,
                onSelect = onSelectAssets,
                modifier = Modifier
                    .weight(1f)
                    .onGloballyPositioned { coords ->
                        tabBounds[MainTab.ASSETS] = coords.boundsInParent()
                    }
            )

            CenterAgeUpTrigger(
                onClick = onAgeUp,
                enabled = ageUpEnabled,
                isLoading = isAgingUp,
                currentAge = currentAge,
                yearCompletedSegments = yearCompletedSegments,
                yearTotalSegments = yearTotalSegments,
                modifier = Modifier
                    .weight(1.32f)
                    .padding(horizontal = 2.dp)
                    .offset(y = (-2).dp)
            )

            val onSelectFamily = remember(selectedTab, onTabSelected) {
                {
                    if (selectedTab == MainTab.FAMILY) onTabSelected(MainTab.LIFE)
                    else onTabSelected(MainTab.FAMILY)
                }
            }
            DockActionTab(
                tab = MainTab.FAMILY,
                label = stringResource(R.string.nav_people),
                icon = Icons.Rounded.Groups,
                selected = selectedTab == MainTab.FAMILY,
                disabled = MainTab.FAMILY in disabledTabs,
                badgeCount = tabBadges[MainTab.FAMILY] ?: 0,
                onSelect = onSelectFamily,
                modifier = Modifier
                    .weight(1f)
                    .onGloballyPositioned { coords ->
                        tabBounds[MainTab.FAMILY] = coords.boundsInParent()
                    }
            )

            val onSelectActions = remember(selectedTab, onTabSelected) {
                {
                    if (selectedTab == MainTab.ACTIONS) onTabSelected(MainTab.LIFE)
                    else onTabSelected(MainTab.ACTIONS)
                }
            }
            DockActionTab(
                tab = MainTab.ACTIONS,
                label = stringResource(R.string.nav_actions),
                icon = Icons.Rounded.Explore,
                selected = selectedTab == MainTab.ACTIONS,
                disabled = MainTab.ACTIONS in disabledTabs,
                badgeCount = tabBadges[MainTab.ACTIONS] ?: 0,
                onSelect = onSelectActions,
                modifier = Modifier
                    .weight(1f)
                    .onGloballyPositioned { coords ->
                        tabBounds[MainTab.ACTIONS] = coords.boundsInParent()
                    }
            )
        }
        }
    }
}

@Composable
private fun DockActionTab(
    tab: MainTab,
    label: String,
    icon: ImageVector,
    selected: Boolean,
    disabled: Boolean,
    badgeCount: Int,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val toneColors = tokens.resolve(tab.semanticTone())
    val showBadge = !disabled && badgeCount > 0
    val feedbackManager = runCatching { LocalFeedbackManager.current }.getOrNull()
    val context = LocalContext.current
    val view = LocalView.current

    val pillBg = when {
        disabled -> tokens.surfaceSunken.copy(alpha = 0.65f)
        selected -> Color.Transparent // Supplied smoothly by sliding spring blob behind Row
        else -> lerp(tokens.surfaceElevated, toneColors.container, 0.22f)
    }
    val pillBorder = when {
        disabled -> tokens.hairline.copy(alpha = 0.45f)
        selected -> Color.Transparent
        else -> tokens.hairline
    }
    val iconTintColor = when {
        disabled -> tokens.inkTertiary.copy(alpha = 0.55f)
        selected -> toneColors.accent
        else -> toneColors.accent.copy(alpha = 0.85f)
    }
    val labelTintColor = when {
        disabled -> tokens.inkTertiary.copy(alpha = 0.55f)
        selected -> toneColors.onContainer
        else -> tokens.inkSecondary
    }
    val actionableDesc = if (showBadge) {
        stringResource(R.string.life_dock_tab_actionable_cd_fmt, label, badgeCount)
    } else {
        label
    }

    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(pillBg)
            .border(
                width = if (selected) 0.dp else 1.dp,
                color = pillBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .semantics(mergeDescendants = true) {
                role = Role.Tab
                this.selected = selected
                contentDescription = actionableDesc
                if (disabled) disabled()
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !disabled,
                onClick = {
                    feedbackManager?.trigger(GameFeedbackEvent.TAB_SWITCH, context, view)
                    onSelect()
                }
            )
            .padding(vertical = 6.dp, horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            MorphingNavTabIcon(
                tab = tab,
                filledIcon = icon,
                selected = selected && !disabled,
                iconTint = iconTintColor,
                duotoneAccent = toneColors.accent,
                size = 20.dp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            androidx.compose.animation.AnimatedVisibility(
                visible = showBadge,
                enter = if (LocalReducedMotion.current) fadeIn(snap()) else {
                    scaleIn(
                        initialScale = 0.4f,
                        animationSpec = MaishaMotion.springSpec(dampingRatio = Spring.DampingRatioMediumBouncy)
                    ) + fadeIn(tween(MaishaMotion.DURATION_MICRO_MS))
                },
                exit = if (LocalReducedMotion.current) fadeOut(snap()) else {
                    scaleOut(targetScale = 0.5f, animationSpec = tween(MaishaMotion.DURATION_MICRO_MS)) +
                        fadeOut(tween(MaishaMotion.DURATION_MICRO_MS))
                },
                modifier = Modifier.offset(x = 2.dp, y = (-3).dp)
            ) {
                DockActionBadge(
                    count = badgeCount,
                    containerColor = toneColors.accent,
                    contentColor = toneColors.onAccent
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = label,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 11.sp),
            fontSize = 10.sp,
            color = labelTintColor,
            textAlign = TextAlign.Center
        )

        if (selected) {
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .width(18.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(toneColors.accent)
            )
        }
    }
}

@Composable
internal fun DockActionBadge(
    count: Int,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    if (count <= 0) return
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    val staticMode = reducedMotion || lowTier
    val ringProgress = remember { Animatable(if (staticMode) 1f else 0f) }
    val popScale = remember { Animatable(1f) }
    LaunchedEffect(count, staticMode) {
        if (!staticMode) {
            popScale.snapTo(0.75f)
            ringProgress.snapTo(0f)
            popScale.animateTo(
                targetValue = 1f,
                animationSpec = MaishaMotion.springSpec(
                    reducedMotion = false,
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
            ringProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = MaishaMotion.EasingEmphasized)
            )
        } else {
            popScale.snapTo(1f)
            ringProgress.snapTo(1f)
        }
    }

    val text = if (count > 9) "9+" else count.toString()
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = popScale.value
                scaleY = popScale.value
            }
            .drawBehind {
                // Static protective halo ring + short animated pop ring on new items
                val haloR = size.maxDimension * 0.52f + 1.5.dp.toPx()
                drawCircle(
                    color = tokens.surface,
                    radius = haloR
                )
                val pulse = ringProgress.value
                if (!staticMode && pulse in 0.01f..0.99f) {
                    val expandR = haloR + pulse * 6.dp.toPx()
                    drawCircle(
                        color = containerColor.copy(alpha = (1f - pulse) * 0.72f),
                        radius = expandR,
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                }
            }
            .clip(CircleShape)
            .background(containerColor)
            .padding(horizontal = 4.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 8.5.sp,
                lineHeight = 9.sp,
                fontFeatureSettings = "tnum"
            ),
            fontWeight = FontWeight.Black,
            color = contentColor,
            maxLines = 1
        )
    }
}

/**
 * Tactile 3D raised center Age button displaying the upcoming age (e.g. `Age 17`) ringed by a
 * segmented **Year Ring** visualizing completed yearly quests and `interactedTypesThisYear` actions.
 */
@Composable
fun CenterAgeUpTrigger(
    onClick: () -> Unit,
    enabled: Boolean,
    isLoading: Boolean,
    currentAge: Int,
    yearCompletedSegments: Int = 0,
    yearTotalSegments: Int = 0,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val positiveColors = tokens.positive
    val reducedMotion = LocalReducedMotion.current
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    val staticMode = reducedMotion || lowTier
    val feedbackManager = runCatching { LocalFeedbackManager.current }.getOrNull()
    val view = LocalView.current

    var pressed by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    val canPress = enabled && !isLoading
    val nextAge = currentAge + 1
    val nextAgeLabel = stringResource(R.string.life_dock_age_next_fmt, nextAge)
    val resolvingLabel = stringResource(R.string.life_dock_age_resolving)
    val segmentsTotal = yearTotalSegments.coerceAtLeast(0)
    val segmentsDone = yearCompletedSegments.coerceIn(0, segmentsTotal)
    val ageCd = stringResource(R.string.life_dock_age_cd_fmt, nextAge)
    val ringStateText = if (segmentsTotal > 0) {
        stringResource(R.string.life_dock_year_ring_state_fmt, segmentsDone, segmentsTotal)
    } else null

    val animatedSegmentsFilled by animateFloatAsState(
        targetValue = segmentsDone.toFloat(),
        animationSpec = MaishaMotion.springSpec(reducedMotion = staticMode),
        label = "yearRingSegments"
    )
    val trackColor = if (tokens.isDark) NavChromePalettes.YearRingTrackDark else NavChromePalettes.YearRingTrackLight
    val allComplete = segmentsTotal > 0 && segmentsDone >= segmentsTotal
    val fillSegmentColor = if (allComplete) NavChromePalettes.YearRingCompleteGold else positiveColors.accent

    val scale by animateFloatAsState(
        targetValue = if (pressed && canPress) 0.94f else 1f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "centerAgeScale"
    )

    val buttonBrush = when {
        !canPress -> Brush.verticalGradient(listOf(tokens.muted.container, tokens.surfaceSunken))
        pressed -> Brush.verticalGradient(listOf(positiveColors.pressed, positiveColors.ledge))
        else -> Brush.verticalGradient(listOf(positiveColors.accent, positiveColors.pressed))
    }
    val lipColor = if (canPress) positiveColors.ledge else tokens.muted.ledge
    val contentColor = if (canPress) positiveColors.onAccent else tokens.inkTertiary

    Box(
        modifier = modifier
            .widthIn(min = 72.dp, max = 108.dp)
            .heightIn(min = 66.dp)
            .padding(4.dp)
            .drawWithCache {
                val inset = -2.6.dp.toPx()
                val l = inset
                val t = inset
                val r = size.width - inset
                val b = size.height - inset
                val corner = 20.5.dp.toPx().coerceAtMost(minOf(r - l, b - t) * 0.48f)
                val d = corner * 2f
                val cx = (l + r) * 0.5f

                // Build clockwise rounded-rect perimeter starting at 12 o'clock so segmented Year Ring
                // follows the pill silhouette equidistantly across both narrow and wide button widths.
                val perimeterPath = Path().apply {
                    moveTo(cx, t)
                    lineTo(r - corner, t)
                    arcTo(Rect(r - d, t, r, t + d), -90f, 90f, false)
                    lineTo(r, b - corner)
                    arcTo(Rect(r - d, b - d, r, b), 0f, 90f, false)
                    lineTo(l + corner, b)
                    arcTo(Rect(l, b - d, l + d, b), 90f, 90f, false)
                    lineTo(l, t + corner)
                    arcTo(Rect(l, t, l + d, t + d), 180f, 90f, false)
                    lineTo(cx, t)
                    close()
                }
                val pathMeasure = PathMeasure().apply { setPath(perimeterPath, false) }
                val totalLength = pathMeasure.length
                val segPath = Path()
                val ringStroke = 3.2.dp.toPx()

                onDrawBehind {
                    if (segmentsTotal <= 0 || totalLength <= 1f) return@onDrawBehind
                    val count = segmentsTotal.coerceIn(1, 12)
                    val gapLen = if (count > 1) 4.5.dp.toPx().coerceAtMost(totalLength / (count * 2.5f)) else 0f
                    val stepLen = totalLength / count.toFloat()
                    val segLen = (stepLen - gapLen).coerceAtLeast(3.dp.toPx())
                    val filledFloat = (animatedSegmentsFilled * count / segmentsTotal.toFloat())
                        .coerceIn(0f, count.toFloat())

                    for (i in 0 until count) {
                        val startDist = i * stepLen + gapLen * 0.5f
                        val endDist = (startDist + segLen).coerceAtMost(totalLength)

                        segPath.reset()
                        if (pathMeasure.getSegment(startDist, endDist, segPath, true)) {
                            drawPath(
                                path = segPath,
                                color = trackColor,
                                style = Stroke(width = ringStroke * 0.85f, cap = StrokeCap.Round)
                            )
                        }

                        val segFill = (filledFloat - i).coerceIn(0f, 1f)
                        if (segFill > 0.01f) {
                            val activeEnd = (startDist + segLen * segFill).coerceAtMost(endDist)
                            segPath.reset()
                            if (pathMeasure.getSegment(startDist, activeEnd, segPath, true)) {
                                drawPath(
                                    path = segPath,
                                    color = fillSegmentColor,
                                    style = Stroke(width = ringStroke, cap = StrokeCap.Round)
                                )
                            }
                        }
                    }
                }
            }
            .scale(scale)
            .shadow(
                elevation = if (canPress && !pressed) 8.dp else 0.dp,
                shape = RoundedCornerShape(18.dp),
                spotColor = positiveColors.accent.copy(alpha = 0.48f)
            )
            .clip(RoundedCornerShape(18.dp))
            .background(lipColor)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = ageCd
                if (!canPress) {
                    disabled()
                    if (isLoading) stateDescription = resolvingLabel
                } else {
                    if (ringStateText != null) {
                        stateDescription = ringStateText
                    }
                    onClick(label = ageCd) {
                        onClick()
                        true
                    }
                }
            }
            .kitSwitchFocusTarget(
                enabled = canPress,
                onFocusedChanged = { isFocused = it },
                onActivate = onClick
            )
            .pointerInput(canPress, onClick) {
                if (!canPress) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                    try {
                        val up = waitForUpOrCancellation()
                        if (up != null) {
                            onClick()
                        }
                    } finally {
                        pressed = false
                    }
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 55.dp)
                .padding(top = if (pressed && canPress) 3.dp else 0.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(buttonBrush)
                .border(
                    width = if (isFocused && canPress) 2.5.dp else 1.dp,
                    color = when {
                        isFocused && canPress -> tokens.inkPrimary
                        canPress -> Color.White.copy(alpha = 0.30f)
                        else -> tokens.hairline
                    },
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 6.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                MaishaButtonPulseDots(
                    color = contentColor,
                    dotSize = 6.dp
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Sunrise,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = nextAgeLabel,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Black,
                        color = contentColor,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Backward-compatible bottom nav fallback delegating to [ActionDockWithCenterAge].
 */
@Composable
fun MaishaBottomNav(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    disabledTabs: ImmutableSet<MainTab> = persistentSetOf(),
    modifier: Modifier = Modifier
) {
    ActionDockWithCenterAge(
        selectedTab = selectedTab,
        onTabSelected = onTabSelected,
        onAgeUp = {},
        ageUpEnabled = false,
        isAgingUp = false,
        currentAge = 0,
        disabledTabs = disabledTabs,
        modifier = modifier
    )
}
