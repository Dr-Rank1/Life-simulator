package com.maisha.game.ui.kit

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetDefaults
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.feedback.HapticType
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.theme.MaishaMotion
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.theme.LocalMaishaContext
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaContext
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaPatternType
import com.maisha.game.ui.theme.MaishaRadius
import com.maisha.game.ui.theme.MaishaSurface
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.containerTransformSheetEntrance
import com.maisha.game.ui.theme.maishaSurface
import com.maisha.game.ui.theme.resolveDefaultContext

/**
 * Standard [ModalBottomSheet] wrapper for all two-level drill-down sheets in Maisha.
 *
 * Enforces Standing Rule 8 (scrollable [Column] with `verticalScroll`, never an unbounded
 * `LazyColumn`), consistent warm surfaces, drag handle, sticky title bar with a 48dp close
 * target, optional sticky bottom CTA bar, navigation bar padding, and IME avoidance.
 *
 * @param title Primary sheet heading.
 * @param onDismiss Invoked when the close button is clicked or the sheet is dismissed.
 * @param subtitle Optional supporting caption rendered beneath [title].
 * @param leadingIcon Optional vector icon shown in a semantic [Tone] medallion beside [title].
 * @param tone Semantic [Tone] accent applied to the header icon medallion.
 * @param sheetState Compose Material 3 [SheetState].
 * @param bottomBar Optional sticky footer rendered below the scrollable body.
 * @param content Scrollable [ColumnScope] body content.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SheetScaffold(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    tone: Tone = Tone.BRAND,
    context: MaishaContext? = null,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    bottomBar: (@Composable () -> Unit)? = null,
    surfaceRecipe: MaishaSurface = MaishaSurface.GLASS,
    headerPattern: MaishaPatternType? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val inheritedDensity = LocalDensity.current
    val inheritedLayoutDirection = LocalLayoutDirection.current
    val resolvedContext = context ?: LocalMaishaContext.current ?: resolveDefaultContext(tone, leadingIcon)
    val feedbackManager = runCatching { LocalFeedbackManager.current }.getOrNull()
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    // Haptic tick whenever the sheet crosses between detents (PartiallyExpanded / Expanded / Hidden).
    var lastDetentTarget by remember(sheetState) { mutableStateOf<SheetValue?>(null) }
    LaunchedEffect(sheetState, feedbackManager) {
        snapshotFlow { sheetState.targetValue }
            .distinctUntilChanged()
            .collect { target ->
                val previous = lastDetentTarget
                lastDetentTarget = target
                if (previous != null && previous != target) {
                    feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                }
            }
    }

    val onPredictiveDismiss = remember(sheetState, onDismiss, scope) {
        {
            scope.launch {
                runCatching { sheetState.hide() }
                onDismiss()
            }
            Unit
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.surface,
        contentColor = tokens.inkPrimary,
        scrimColor = tokens.scrim,
        shape = RoundedCornerShape(topStart = MaishaRadius.sheet, topEnd = MaishaRadius.sheet),
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false),
        dragHandle = { KitSheetDragHandle() },
        modifier = modifier
    ) {
        CompositionLocalProvider(
            LocalDensity provides inheritedDensity,
            LocalLayoutDirection provides inheritedLayoutDirection,
            LocalMaishaContext provides resolvedContext
        ) {
            SheetScaffoldContent(
                title = title,
                onDismiss = onPredictiveDismiss,
                subtitle = subtitle,
                leadingIcon = leadingIcon,
                tone = tone,
                context = resolvedContext,
                bottomBar = bottomBar,
                surfaceRecipe = surfaceRecipe,
                headerPattern = headerPattern,
                content = content
            )
        }
    }
}

/**
 * Interior structural layout for [SheetScaffold], separated cleanly for unit/screenshot
 * inspection alongside live modal hosting.
 */
@Composable
fun SheetScaffoldContent(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    tone: Tone = Tone.BRAND,
    context: MaishaContext? = null,
    scrollOffsetOverridePx: Float? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    surfaceRecipe: MaishaSurface = MaishaSurface.GLASS,
    headerPattern: MaishaPatternType? = null,
    predictiveBackEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    val effectiveContext = context ?: LocalMaishaContext.current ?: resolveDefaultContext(tone, leadingIcon)
    val scrollState = rememberScrollState()
    val bannerCollapseState = rememberContextBannerCollapseState()
    val collapseRangePx = bannerCollapseState.collapseRangePx
    val nestedScrollConnection = remember(bannerCollapseState, scrollState) {
        bannerCollapseState.createNestedScroll { scrollState.value == 0 }
    }

    val effectiveScrollPx = scrollOffsetOverridePx ?: if (scrollState.maxValue > 0) {
        maxOf(bannerCollapseState.scrollOffsetPx, scrollState.value.toFloat())
    } else {
        bannerCollapseState.scrollOffsetPx
    }

    val reducedMotion = LocalReducedMotion.current
    var entered by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(reducedMotion) {
        entered = true
    }

    var backGestureProgress by remember { mutableFloatStateOf(0f) }
    val cancelSnapProgress = remember { Animatable(0f) }
    PredictiveBackHandler(enabled = predictiveBackEnabled) { progressFlow: Flow<BackEventCompat> ->
        try {
            progressFlow.collect { event ->
                backGestureProgress = event.progress.coerceIn(0f, 1f)
            }
            backGestureProgress = 0f
            onDismiss()
        } catch (_: CancellationException) {
            val start = backGestureProgress
            backGestureProgress = 0f
            if (!reducedMotion && start > 0f) {
                cancelSnapProgress.snapTo(start)
                cancelSnapProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = MaishaMotion.springSpec(reducedMotion = false)
                )
            }
        }
    }
    val liveBackProgress = if (backGestureProgress > 0f) backGestureProgress else cancelSnapProgress.value

    CompositionLocalProvider(LocalMaishaContext provides effectiveContext) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .graphicsLayer {
                    if (liveBackProgress <= 0f) return@graphicsLayer
                    if (reducedMotion) {
                        alpha = (1f - liveBackProgress * 0.25f).coerceIn(0.65f, 1f)
                    } else {
                        val s = 1f - liveBackProgress * 0.055f
                        scaleX = s
                        scaleY = s
                        translationY = liveBackProgress * 44.dp.toPx()
                        alpha = (1f - liveBackProgress * 0.14f).coerceIn(0.72f, 1f)
                    }
                }
                .containerTransformSheetEntrance(visible = entered)
                .maishaSurface(
                    recipe = if (surfaceRecipe == MaishaSurface.GLASS && lowTier) MaishaSurface.PAPER else surfaceRecipe,
                    tone = Tone.NEUTRAL,
                    tokens = tokens,
                    lowTier = lowTier,
                    cornerRadius = 0.dp,
                    customBaseColor = tokens.surface,
                    borderColorOverride = Color.Transparent,
                    includeOuterShadow = false
                )
                .heightIn(max = 700.dp)
                .nestedScroll(nestedScrollConnection)
                .imePadding()
                .navigationBarsPadding()
        ) {
            ContextHeaderBanner(
                context = effectiveContext,
                title = title,
                subtitle = subtitle,
                leadingIcon = leadingIcon,
                scrollOffsetPx = effectiveScrollPx,
                collapseRangePx = collapseRangePx,
                expandedHeight = 70.dp,
                collapsedHeight = 48.dp,
                darkTheme = tokens.isDark,
                onDismiss = onDismiss
            )

            HorizontalDivider(thickness = 1.dp, color = tokens.hairline)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )

            if (bottomBar != null) {
                HorizontalDivider(thickness = 1.dp, color = tokens.hairline)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.surfaceElevated)
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    bottomBar()
                }
            }
        }
    }
}

@Composable
private fun KitSheetDragHandle() {
    val tokens = MaishaKitTheme.tokens
    val handleCd = stringResource(R.string.kit_sheet_drag_handle_cd)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp)
            .semantics { contentDescription = handleCd },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(tokens.hairline)
        )
    }
}
