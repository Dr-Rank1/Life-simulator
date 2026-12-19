package com.maisha.game.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.RelationType
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.avatar.ExpressionResolver
import com.maisha.game.ui.avatar.rememberCachedAvatarBitmap
import com.maisha.game.ui.kit.EmptyState
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.PeopleCareerVisualPalettes
import com.maisha.game.ui.theme.Tone
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val TREE_COLS_PER_SUBROW = 5
private val NODE_COL_STEP_DP = 130.dp
private val ROW_BAND_GAP_DP = 138.dp
private val TREE_PADDING_X_DP = 72.dp
private val TREE_PADDING_TOP_DP = 44.dp
private val TREE_PADDING_BOTTOM_DP = 48.dp
private val AVATAR_DIAMETER_DP = 52.dp
private val RING_RADIUS_DP = 29.dp

private const val TREE_MIN_ZOOM = 0.55f
private const val TREE_MAX_ZOOM = 1.45f
private const val TREE_LOD_SUBTITLE_ZOOM = 0.80f

private enum class TreeBand {
    ANCESTRY,
    PARENTS,
    YOUR_GEN,
    CHILDREN,
    GRANDCHILDREN,
    CIRCLE
}

@Immutable
private data class TreeNodeLayout(
    val key: String,
    val person: Person?, // null for player root
    val name: String,
    val subtitle: String,
    val band: TreeBand,
    val centerX: Float,
    val centerY: Float,
    val bondLevel: Int,
    val alive: Boolean,
    val isPlayer: Boolean,
    val isMarriedLink: Boolean,
    val isHeir: Boolean = false
)

@Immutable
private data class TreeEdge(
    val start: Offset,
    val end: Offset,
    val dashed: Boolean = false,
    val warmSpouse: Boolean = false,
    val hasSpouseGlyph: Boolean = false,
    val bondLevel: Int = 65,
    val aliveLink: Boolean = true,
    val isChildBranch: Boolean = false
)

@Immutable
private data class TreeBandHeader(
    val band: TreeBand,
    val label: String,
    val centerX: Float,
    val y: Float,
    val minY: Float,
    val maxY: Float
)

@Immutable
private data class FamilyTreeGraph(
    val widthPx: Float,
    val heightPx: Float,
    val widthDp: Dp,
    val heightDp: Dp,
    val playerCenterX: Float,
    val playerCenterY: Float,
    val childrenStartY: Float,
    val nodes: List<TreeNodeLayout>,
    val edges: List<TreeEdge>,
    val headers: List<TreeBandHeader>
)

@Immutable
private data class NodeRenderEntry(
    val node: TreeNodeLayout,
    val bitmap: ImageBitmap?,
    val accessibilityLabel: String
)

@Composable
private fun treeRelationLabel(member: Person): String = when (member.relation) {
    RelationType.MOTHER -> stringResource(R.string.relation_mother)
    RelationType.FATHER -> stringResource(R.string.relation_father)
    RelationType.SIBLING -> stringResource(R.string.relation_sibling)
    RelationType.SPOUSE -> if (member.isMarried) {
        stringResource(R.string.relation_spouse)
    } else {
        stringResource(R.string.relation_partner)
    }
    RelationType.CHILD -> stringResource(R.string.relation_child)
    RelationType.GRANDCHILD -> stringResource(R.string.relation_grandchild)
    RelationType.FRIEND -> stringResource(R.string.relation_friend)
    RelationType.BEST_FRIEND -> stringResource(R.string.relation_best_friend)
    RelationType.ENEMY -> stringResource(R.string.relation_enemy)
}

/**
 * Pannable & zoomable botanical Canvas family tree.
 *
 * - Curved Bezier vine branches with bond-scaled foliage (`HIGH`/`MEDIUM`; clean Bezier curves on `LOW`).
 * - Bond-tinted progress rings, subtle Heir crown, neutral botanical memorial wreath, generation wash bands.
 * - LOD name pills (hides subtitles smoothly when zoomed out), corner minimap radar, and `600 ms` child branch growth.
 * - Zero DrawScope allocations during pan/zoom (`graphicsLayer` hardware translation + scale).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FamilyTreeCanvas(
    character: Character,
    people: List<Person>,
    onMemberClick: (Person) -> Unit,
    modifier: Modifier = Modifier
) {
    if (people.isEmpty() && character.ancestryHistory.isEmpty()) {
        EmptyState(
            title = stringResource(R.string.family_tree_empty_title),
            body = stringResource(R.string.family_tree_empty_body),
            icon = AppIcons.TreeView,
            tone = Tone.INFO,
            vectorIllustration = { JuaMascot(pose = JuaPose.WAVE, size = 58.dp) },
            modifier = modifier.fillMaxWidth()
        )
        return
    }

    val tokens = MaishaKitTheme.tokens
    val density = LocalDensity.current
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    val reducedMotion = LocalReducedMotion.current
    val skipMotion = lowTier || reducedMotion
    val avatarSizePx = remember(density) { with(density) { AVATAR_DIAMETER_DP.roundToPx() } }

    val parentsLabel = stringResource(R.string.family_tree_parents_gen)
    val ancestryHeaderLabel = stringResource(R.string.family_tree_lineage_header)
    val ancestrySubtitles = remember(character.ancestryHistory) {
        character.ancestryHistory.associate { entry ->
            "anc_${entry.generationNumber}" to "Gen ${entry.generationNumber}"
        }
    }
    val yourGenLabel = stringResource(R.string.family_tree_your_gen)
    val childrenLabel = stringResource(R.string.family_tree_children_gen)
    val grandchildrenLabel = stringResource(R.string.family_tree_grandchildren_gen)
    val circleLabel = stringResource(R.string.family_tree_circle_gen)
    val youLabel = stringResource(R.string.family_tree_you)
    val deceasedSuffix = stringResource(R.string.family_tree_deceased_suffix)
    val heirTag = stringResource(R.string.family_tree_heir_badge)

    val livingChildrenCount = remember(people) {
        people.count { it.relation == RelationType.CHILD && it.alive }
    }
    val childGrowthAnim = remember(livingChildrenCount, skipMotion) {
        Animatable(if (skipMotion || livingChildrenCount == 0) 1f else 0f)
    }
    LaunchedEffect(livingChildrenCount, skipMotion) {
        if (!skipMotion && livingChildrenCount > 0) {
            childGrowthAnim.snapTo(0f)
            childGrowthAnim.animateTo(1f, tween(durationMillis = 600, easing = FastOutSlowInEasing))
        } else {
            childGrowthAnim.snapTo(1f)
        }
    }

    val resolvedLabels = HashMap<String, String>(people.size)
    people.forEach { p ->
        val rel = treeRelationLabel(p)
        resolvedLabels[p.id] = if (p.alive) rel else "$rel · $deceasedSuffix"
    }

    val colStepPx = with(density) { NODE_COL_STEP_DP.toPx() }
    val bandGapPx = with(density) { ROW_BAND_GAP_DP.toPx() }
    val padXPx = with(density) { TREE_PADDING_X_DP.toPx() }
    val padTopPx = with(density) { TREE_PADDING_TOP_DP.toPx() }
    val padBottomPx = with(density) { TREE_PADDING_BOTTOM_DP.toPx() }

    val graph = remember(
        character.name,
        character.age,
        character.will,
        character.ancestryHistory,
        people,
        resolvedLabels.entries.toList(),
        colStepPx,
        bandGapPx,
        padXPx,
        padTopPx,
        padBottomPx
    ) {
        buildFamilyTreeGraph(
            character = character,
            people = people,
            ancestryLabel = ancestryHeaderLabel,
            ancestrySubtitles = ancestrySubtitles,
            youLabel = youLabel,
            parentsLabel = parentsLabel,
            yourGenLabel = yourGenLabel,
            childrenLabel = childrenLabel,
            grandchildrenLabel = grandchildrenLabel,
            circleLabel = circleLabel,
            relationSubtitles = resolvedLabels,
            colStepPx = colStepPx,
            bandGapPx = bandGapPx,
            padXPx = padXPx,
            padTopPx = padTopPx,
            padBottomPx = padBottomPx,
            density = density
        )
    }

    val nodeEntries: List<NodeRenderEntry> = graph.nodes.map { node ->
        val p = node.person
        val config = p?.avatarConfig ?: character.avatarConfig
        val age = if (p != null) p.age else if (node.isPlayer) character.age else 72
        val expression = when {
            p != null -> if (!p.alive) Expression.NEUTRAL else ExpressionResolver.resolvePersonExpression(p)
            node.isPlayer -> ExpressionResolver.resolveExpression(character, null)
            else -> Expression.NEUTRAL
        }
        val bmp = rememberCachedAvatarBitmap(
            config = config,
            age = age,
            expression = expression,
            sizePx = avatarSizePx
        )
        val baseSub = if (node.isHeir) "${node.subtitle} · $heirTag" else node.subtitle
        val cd = when {
            node.isPlayer -> "${character.name}, $youLabel"
            p == null -> stringResource(R.string.family_tree_deceased_cd, node.name, node.subtitle)
            !p.alive -> stringResource(R.string.family_tree_deceased_cd, p.name, node.subtitle)
            else -> stringResource(R.string.family_tree_node_cd, p.name, baseSub, p.relationshipLevel)
        }
        NodeRenderEntry(
            node = node,
            bitmap = bmp,
            accessibilityLabel = cd
        )
    }

    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    val showSubtitlesLod by remember {
        derivedStateOf { zoomScale >= TREE_LOD_SUBTITLE_ZOOM }
    }

    fun clampPan(raw: Offset, vp: IntSize, scale: Float): Offset {
        if (vp.width <= 0 || vp.height <= 0) return raw
        val scaledW = graph.widthPx * scale
        val scaledH = graph.heightPx * scale
        val minX = -(scaledW - vp.width).coerceAtLeast(0f) - 24f
        val maxX = if (scaledW < vp.width) (vp.width - scaledW) * 0.5f + 24f else 24f
        val minY = -(scaledH - vp.height).coerceAtLeast(0f) - 24f
        val maxY = 16f
        return Offset(
            x = raw.x.coerceIn(minX, max(minX, maxX)),
            y = raw.y.coerceIn(minY, max(minY, maxY))
        )
    }

    var panOffset by remember(graph.playerCenterX, viewportSize.width, graph.heightPx) {
        val initialX = if (viewportSize.width > 0) {
            (viewportSize.width / 2f - graph.playerCenterX * zoomScale)
        } else 0f
        mutableStateOf(clampPan(Offset(initialX, 0f), viewportSize, zoomScale))
    }

    val grayscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    val textMeasurer = rememberTextMeasurer()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.family_tree_hint),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.inkSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .align(Alignment.CenterVertically)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val isZoomedOut = zoomScale < 0.88f
                TagChip(
                    label = stringResource(
                        if (isZoomedOut) R.string.family_tree_reset_zoom_btn else R.string.family_tree_fit_btn
                    ),
                    tone = if (isZoomedOut) Tone.WARM else Tone.NEUTRAL,
                    onClick = {
                        val nextScale = if (isZoomedOut || viewportSize.width <= 0) {
                            1f
                        } else {
                            min(
                                viewportSize.width / graph.widthPx.coerceAtLeast(1f),
                                viewportSize.height / graph.heightPx.coerceAtLeast(1f)
                            ).coerceIn(TREE_MIN_ZOOM, 1f)
                        }
                        zoomScale = nextScale
                        val cx = if (viewportSize.width > 0) viewportSize.width / 2f - graph.playerCenterX * nextScale else 0f
                        panOffset = clampPan(Offset(cx, 0f), viewportSize, nextScale)
                    },
                    modifier = Modifier.testTag("family_tree_zoom_toggle")
                )
                TagChip(
                    label = stringResource(R.string.family_tree_center_btn),
                    tone = Tone.INFO,
                    leadingIcon = AppIcons.TreeView,
                    onClick = {
                        val targetX = if (viewportSize.width > 0) {
                            viewportSize.width / 2f - graph.playerCenterX * zoomScale
                        } else 0f
                        panOffset = clampPan(Offset(targetX, 0f), viewportSize, zoomScale)
                    }
                )
            }
        }

        LedgeCard(
            variant = LedgeCardVariant.SUNKEN,
            tone = Tone.NEUTRAL,
            hasLedge = false,
            cornerRadius = 16.dp,
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(470.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .testTag("family_tree_viewport")
                    .onSizeChanged { newSize ->
                        viewportSize = newSize
                        panOffset = clampPan(panOffset, newSize, zoomScale)
                    }
                    .pointerInput(graph.widthPx, graph.heightPx, viewportSize) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (zoomScale * zoom).coerceIn(TREE_MIN_ZOOM, TREE_MAX_ZOOM)
                            zoomScale = nextScale
                            panOffset = clampPan(panOffset + pan, viewportSize, nextScale)
                        }
                    },
                contentAlignment = Alignment.TopStart
            ) {
                val hitSizeDp = 76.dp
                val hitHalfPx = with(density) { (hitSizeDp / 2f).toPx() }

                Box(
                    modifier = Modifier
                        .wrapContentSize(align = Alignment.TopStart, unbounded = true)
                        .size(graph.widthDp, graph.heightDp)
                        .graphicsLayer {
                            translationX = panOffset.x
                            translationY = panOffset.y
                            scaleX = zoomScale
                            scaleY = zoomScale
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                ) {
                    TreeCanvasSurface(
                        graph = graph,
                        nodeEntries = nodeEntries,
                        grayscaleFilter = grayscaleFilter,
                        textMeasurer = textMeasurer,
                        showSubtitles = showSubtitlesLod,
                        lowTier = lowTier,
                        childGrowthProvider = { childGrowthAnim.value },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Clickable accessible node overlays anchored cleanly in scaled layer
                    nodeEntries.forEach { entry ->
                        val node = entry.node
                        val person = node.person ?: return@forEach
                        val leftPx = (node.centerX - hitHalfPx).roundToInt()
                        val topPx = (node.centerY - hitHalfPx + 6f).roundToInt()
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(leftPx, topPx) }
                                .size(hitSizeDp)
                                .heightIn(min = 48.dp)
                                .testTag("family_tree_node_${person.id}")
                                .semantics {
                                    role = Role.Button
                                    contentDescription = entry.accessibilityLabel
                                }
                                .clickable { onMemberClick(person) }
                        )
                    }
                }

                // Minimap overview radar anchored in bottom-right corner for larger trees
                if (graph.nodes.size >= 8) {
                    TreeMinimapOverlay(
                        graph = graph,
                        panOffsetProvider = { panOffset },
                        zoomScaleProvider = { zoomScale },
                        viewportSizeProvider = { viewportSize },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TreeMinimapOverlay(
    graph: FamilyTreeGraph,
    panOffsetProvider: () -> Offset,
    zoomScaleProvider: () -> Float,
    viewportSizeProvider: () -> IntSize,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val minimapCd = stringResource(R.string.family_tree_minimap_cd)
    val nodeDotColor = tokens.inkSecondary
    val playerDotColor = tokens.brand.accent
    val viewportBoxColor = tokens.warm.accent

    Box(
        modifier = modifier
            .size(width = 76.dp, height = 54.dp)
            .testTag("family_tree_minimap")
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.surface.copy(alpha = 0.86f))
            .border(1.dp, tokens.hairline, RoundedCornerShape(10.dp))
            .semantics { contentDescription = minimapCd }
            .drawBehind {
                val pad = 6.dp.toPx()
                val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
                val usableH = (size.height - pad * 2f).coerceAtLeast(1f)
                val sx = usableW / graph.widthPx.coerceAtLeast(1f)
                val sy = usableH / graph.heightPx.coerceAtLeast(1f)
                val scale = min(sx, sy)
                val offsetX = pad + (usableW - graph.widthPx * scale) * 0.5f
                val offsetY = pad + (usableH - graph.heightPx * scale) * 0.5f

                for (node in graph.nodes) {
                    val nx = offsetX + node.centerX * scale
                    val ny = offsetY + node.centerY * scale
                    drawCircle(
                        color = if (node.isPlayer) playerDotColor else if (node.isHeir) PeopleCareerVisualPalettes.HeirCrownGold else nodeDotColor,
                        radius = if (node.isPlayer) 2.8.dp.toPx() else 1.8.dp.toPx(),
                        center = Offset(nx, ny),
                        alpha = if (node.alive) 0.95f else 0.45f
                    )
                }

                val vp = viewportSizeProvider()
                val zoom = zoomScaleProvider().coerceAtLeast(0.1f)
                val pan = panOffsetProvider()
                if (vp.width > 0 && vp.height > 0) {
                    val visibleLeft = (-pan.x / zoom).coerceIn(0f, graph.widthPx)
                    val visibleTop = (-pan.y / zoom).coerceIn(0f, graph.heightPx)
                    val visibleW = (vp.width / zoom).coerceAtMost(graph.widthPx)
                    val visibleH = (vp.height / zoom).coerceAtMost(graph.heightPx)
                    drawRect(
                        color = viewportBoxColor,
                        topLeft = Offset(offsetX + visibleLeft * scale, offsetY + visibleTop * scale),
                        size = Size((visibleW * scale).coerceAtLeast(4f), (visibleH * scale).coerceAtLeast(4f)),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
            }
    )
}

@Composable
private fun TreeCanvasSurface(
    graph: FamilyTreeGraph,
    nodeEntries: List<NodeRenderEntry>,
    grayscaleFilter: ColorFilter,
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
    showSubtitles: Boolean,
    lowTier: Boolean,
    childGrowthProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val nameStyle = MaterialTheme.typography.labelMedium.copy(
        fontWeight = FontWeight.Bold,
        fontSize = 11.5.sp,
        color = tokens.inkPrimary
    )
    val nameMutedStyle = nameStyle.copy(color = tokens.inkSecondary)
    val subStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = 9.5.sp,
        color = tokens.inkSecondary
    )
    val bandLabelStyle = MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 0.8.sp,
        color = tokens.inkTertiary
    )

    Spacer(
        modifier = modifier.drawWithCache {
            val avatarRadius = AVATAR_DIAMETER_DP.toPx() / 2f
            val avatarSizeInt = IntSize(
                (avatarRadius * 2f).roundToInt().coerceAtLeast(1),
                (avatarRadius * 2f).roundToInt().coerceAtLeast(1)
            )
            val ringRadius = RING_RADIUS_DP.toPx()
            val ringStroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            val trackStroke = Stroke(width = 3.dp.toPx())
            val edgeStrokeWidth = 2.dp.toPx()
            val leafStroke = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            val pillHeight = 20.dp.toPx()
            val pillHalfWidth = 58.dp.toPx()
            val ringDiameter = ringRadius * 2f
            val labelPillCorner = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            val bandCorner = CornerRadius(14.dp.toPx(), 14.dp.toPx())

            val headerLayouts: List<Pair<TreeBandHeader, TextLayoutResult>> = graph.headers.map { header ->
                header to textMeasurer.measure(
                    text = header.label.uppercase(),
                    style = bandLabelStyle,
                    maxLines = 1
                )
            }

            // Precompute curved Bezier vine paths + bond-scaled botanical leaves
            class PreparedEdge(
                val path: Path,
                val leafPath: Path?,
                val leafColor: Color,
                val dashed: Boolean,
                val warmSpouse: Boolean,
                val bondColor: Color,
                val isChildBranch: Boolean
            )

            val preparedEdges = graph.edges.map { edge ->
                val p = Path()
                val dx = edge.end.x - edge.start.x
                val dy = edge.end.y - edge.start.y
                p.moveTo(edge.start.x, edge.start.y)
                if (abs(dx) < 3f || abs(dy) < 3f) {
                    p.lineTo(edge.end.x, edge.end.y)
                } else {
                    val midY = (edge.start.y + edge.end.y) * 0.5f
                    p.cubicTo(
                        edge.start.x,
                        midY,
                        edge.end.x,
                        midY,
                        edge.end.x,
                        edge.end.y
                    )
                }

                val leafSize = when {
                    lowTier || edge.dashed || !edge.aliveLink -> 0f
                    edge.bondLevel >= 70 -> 5.8.dp.toPx()
                    edge.bondLevel >= 40 -> 4.3.dp.toPx()
                    else -> 3.dp.toPx()
                }
                val leafPath = if (leafSize > 0f && abs(dx) + abs(dy) > 22f) {
                    val mx = (edge.start.x + edge.end.x) * 0.5f
                    val my = (edge.start.y + edge.end.y) * 0.5f
                    Path().apply {
                        moveTo(mx, my)
                        quadraticTo(mx + leafSize * 1.1f, my - leafSize * 0.9f, mx + leafSize * 1.7f, my - leafSize * 0.25f)
                        quadraticTo(mx + leafSize * 0.8f, my + leafSize * 0.35f, mx, my)
                        close()
                    }
                } else {
                    null
                }
                val leafCol = when {
                    edge.bondLevel >= 70 -> PeopleCareerVisualPalettes.VineLeafLush
                    edge.bondLevel >= 40 -> PeopleCareerVisualPalettes.VineLeafMid
                    else -> PeopleCareerVisualPalettes.VineLeafMuted
                }
                val edgeCol = when {
                    edge.warmSpouse -> tokens.warm.accent
                    edge.dashed -> tokens.hairline
                    edge.bondLevel >= 70 -> tokens.positive.accent.copy(alpha = 0.62f)
                    else -> tokens.hairline
                }
                PreparedEdge(
                    path = p,
                    leafPath = leafPath,
                    leafColor = leafCol,
                    dashed = edge.dashed,
                    warmSpouse = edge.warmSpouse,
                    bondColor = edgeCol,
                    isChildBranch = edge.isChildBranch
                )
            }

            class PreparedNode(
                val entry: NodeRenderEntry,
                val ringTopLeft: Offset,
                val ringRectSize: Size,
                val avatarDstOffset: IntOffset,
                val circleClipPath: Path,
                val crownPath: Path?,
                val wreathPaths: List<Path>,
                val ringColor: Color,
                val sweepDeg: Float,
                val pillTopLeft: Offset,
                val pillSizeFull: Size,
                val pillSizeCompact: Size,
                val nameLayout: TextLayoutResult,
                val namePos: Offset,
                val subLayout: TextLayoutResult,
                val subPos: Offset
            )

            val preparedNodes = nodeEntries.map { entry ->
                val node = entry.node
                val center = Offset(node.centerX, node.centerY)
                val clipPath = Path().apply {
                    addOval(
                        Rect(
                            left = center.x - avatarRadius,
                            top = center.y - avatarRadius,
                            right = center.x + avatarRadius,
                            bottom = center.y + avatarRadius
                        )
                    )
                }

                // Subtle 3-point Heir crown perched above top of ring
                val crownPath = if (node.isHeir && node.alive) {
                    val cyCrown = center.y - ringRadius - 2.dp.toPx()
                    val cw = 10.dp.toPx()
                    val ch = 8.dp.toPx()
                    Path().apply {
                        moveTo(center.x - cw * 0.7f, cyCrown)
                        lineTo(center.x - cw * 0.85f, cyCrown - ch * 0.75f)
                        lineTo(center.x - cw * 0.3f, cyCrown - ch * 0.35f)
                        lineTo(center.x, cyCrown - ch)
                        lineTo(center.x + cw * 0.3f, cyCrown - ch * 0.35f)
                        lineTo(center.x + cw * 0.85f, cyCrown - ch * 0.75f)
                        lineTo(center.x + cw * 0.7f, cyCrown)
                        close()
                    }
                } else {
                    null
                }

                // Neutral botanical memorial wreath for deceased members
                val wreathPaths = if (!node.alive) {
                    val wx = center.x + ringRadius * 0.72f
                    val wy = center.y + ringRadius * 0.68f
                    val r = 6.dp.toPx()
                    listOf(
                        Path().apply {
                            moveTo(wx, wy + r * 0.8f)
                            quadraticTo(wx - r * 1.1f, wy, wx - r * 0.3f, wy - r * 0.9f)
                        },
                        Path().apply {
                            moveTo(wx, wy + r * 0.8f)
                            quadraticTo(wx + r * 1.1f, wy, wx + r * 0.3f, wy - r * 0.9f)
                        }
                    )
                } else {
                    emptyList()
                }

                val ringColor = when {
                    node.isPlayer -> tokens.brand.accent
                    node.isHeir && node.alive -> PeopleCareerVisualPalettes.HeirCrownGold
                    !node.alive -> tokens.inkTertiary.copy(alpha = 0.55f)
                    node.bondLevel >= 70 -> tokens.positive.accent
                    node.bondLevel >= 40 -> tokens.warm.accent
                    else -> tokens.danger.accent
                }
                val sweepDeg = when {
                    node.isPlayer -> 360f
                    !node.alive -> 360f
                    else -> (node.bondLevel.coerceIn(0, 100) / 100f) * 360f
                }

                val nameLayout = textMeasurer.measure(
                    text = node.name,
                    style = if (node.alive) nameStyle else nameMutedStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    constraints = Constraints(maxWidth = (pillHalfWidth * 2f - 8f).roundToInt().coerceAtLeast(24))
                )
                val subLayout = textMeasurer.measure(
                    text = node.subtitle,
                    style = subStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    constraints = Constraints(maxWidth = (pillHalfWidth * 2f - 8f).roundToInt().coerceAtLeast(24))
                )

                val nameY = center.y + ringRadius + 5.dp.toPx()
                val subY = nameY + nameLayout.size.height + 1.dp.toPx()

                PreparedNode(
                    entry = entry,
                    ringTopLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                    ringRectSize = Size(ringDiameter, ringDiameter),
                    avatarDstOffset = IntOffset(
                        (center.x - avatarRadius).roundToInt(),
                        (center.y - avatarRadius).roundToInt()
                    ),
                    circleClipPath = clipPath,
                    crownPath = crownPath,
                    wreathPaths = wreathPaths,
                    ringColor = ringColor,
                    sweepDeg = sweepDeg,
                    pillTopLeft = Offset(center.x - pillHalfWidth, nameY - 2.dp.toPx()),
                    pillSizeFull = Size(pillHalfWidth * 2f, nameLayout.size.height + subLayout.size.height + pillHeight * 0.25f),
                    pillSizeCompact = Size(pillHalfWidth * 2f, nameLayout.size.height + pillHeight * 0.2f),
                    nameLayout = nameLayout,
                    namePos = Offset(center.x - nameLayout.size.width / 2f, nameY),
                    subLayout = subLayout,
                    subPos = Offset(center.x - subLayout.size.width / 2f, subY)
                )
            }

            val unionDiamonds = graph.edges.filter { it.hasSpouseGlyph }.map { edge ->
                val mid = Offset((edge.start.x + edge.end.x) / 2f, (edge.start.y + edge.end.y) / 2f)
                val r = 5.dp.toPx()
                mid to Path().apply {
                    moveTo(mid.x, mid.y - r)
                    lineTo(mid.x + r, mid.y)
                    lineTo(mid.x, mid.y + r)
                    lineTo(mid.x - r, mid.y)
                    close()
                }
            }

            val bandPadX = 14.dp.toPx()
            val childStartY = graph.childrenStartY

            onDrawBehind {
                // 0. Subtle horizontal generation bands
                headerLayouts.forEach { (header, layout) ->
                    val bandTint = when (header.band) {
                        TreeBand.ANCESTRY -> tokens.warm.accent
                        TreeBand.PARENTS -> tokens.info.accent
                        TreeBand.YOUR_GEN -> tokens.brand.accent
                        TreeBand.CHILDREN -> tokens.positive.accent
                        TreeBand.GRANDCHILDREN -> tokens.warm.accent
                        TreeBand.CIRCLE -> tokens.muted.accent
                    }
                    drawRoundRect(
                        color = bandTint.copy(alpha = 0.045f),
                        topLeft = Offset(bandPadX, header.minY),
                        size = Size((size.width - bandPadX * 2f).coerceAtLeast(1f), (header.maxY - header.minY).coerceAtLeast(40f)),
                        cornerRadius = bandCorner
                    )
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(
                            x = (header.centerX - layout.size.width / 2f).coerceAtLeast(18f),
                            y = header.y
                        )
                    )
                }

                // 1. Curved botanical vine connectors (child branches animate downward over 600ms)
                val childGrowth = childGrowthProvider().coerceIn(0f, 1f)
                preparedEdges.forEach { edge ->
                    val stroke = Stroke(
                        width = if (edge.warmSpouse) edgeStrokeWidth * 1.35f else edgeStrokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = if (edge.dashed) dashEffect else null
                    )
                    if (edge.isChildBranch && childGrowth < 0.99f) {
                        val maxClipY = childStartY + (size.height - childStartY) * childGrowth
                        clipRect(left = 0f, top = 0f, right = size.width, bottom = maxClipY) {
                            drawPath(path = edge.path, color = edge.bondColor, style = stroke)
                            edge.leafPath?.let { drawPath(path = it, color = edge.leafColor) }
                        }
                    } else {
                        drawPath(path = edge.path, color = edge.bondColor, style = stroke)
                        edge.leafPath?.let { drawPath(path = it, color = edge.leafColor) }
                    }
                }
                unionDiamonds.forEach { (_, path) ->
                    drawPath(path = path, color = tokens.surface)
                    drawPath(path = path, color = tokens.warm.accent, style = trackStroke)
                }

                // 2. Cached avatar nodes + bond rings + heir crown + memorial wreath + LOD name pills
                preparedNodes.forEach { pNode ->
                    val node = pNode.entry.node
                    val center = Offset(node.centerX, node.centerY)

                    drawCircle(
                        color = if (node.alive) tokens.surface else tokens.surfaceSunken,
                        radius = avatarRadius,
                        center = center
                    )

                    val bmp = pNode.entry.bitmap
                    if (bmp != null) {
                        clipPath(pNode.circleClipPath) {
                            drawImage(
                                image = bmp,
                                dstOffset = pNode.avatarDstOffset,
                                dstSize = avatarSizeInt,
                                alpha = if (node.alive) 1f else 0.58f,
                                colorFilter = if (node.alive) null else grayscaleFilter
                            )
                        }
                    }

                    // Bond track ring + progress sweep
                    drawArc(
                        color = tokens.hairline,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = pNode.ringTopLeft,
                        size = pNode.ringRectSize,
                        style = trackStroke
                    )
                    if (pNode.sweepDeg > 1f) {
                        drawArc(
                            color = pNode.ringColor,
                            startAngle = -90f,
                            sweepAngle = pNode.sweepDeg,
                            useCenter = false,
                            topLeft = pNode.ringTopLeft,
                            size = pNode.ringRectSize,
                            style = ringStroke
                        )
                    }

                    // Subtle golden Heir crown above eligible Heir node
                    pNode.crownPath?.let { crown ->
                        drawPath(path = crown, color = PeopleCareerVisualPalettes.HeirCrownGold)
                        drawPath(
                            path = crown,
                            color = PeopleCareerVisualPalettes.HeirCrownHighlight,
                            style = leafStroke
                        )
                    }

                    // Neutral botanical memorial wreath on deceased relatives
                    if (pNode.wreathPaths.isNotEmpty()) {
                        val badgeCenter = Offset(center.x + ringRadius * 0.72f, center.y + ringRadius * 0.68f)
                        drawCircle(color = tokens.surface, radius = 8.5.dp.toPx(), center = badgeCenter)
                        pNode.wreathPaths.forEach { wPath ->
                            drawPath(
                                path = wPath,
                                color = PeopleCareerVisualPalettes.DeceasedWreathSage,
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }

                    // LOD Name / Subtitle pills
                    drawRoundRect(
                        color = tokens.surface.copy(alpha = if (node.alive) 0.92f else 0.72f),
                        topLeft = pNode.pillTopLeft,
                        size = if (showSubtitles) pNode.pillSizeFull else pNode.pillSizeCompact,
                        cornerRadius = labelPillCorner
                    )
                    drawText(textLayoutResult = pNode.nameLayout, topLeft = pNode.namePos)
                    if (showSubtitles) {
                        drawText(textLayoutResult = pNode.subLayout, topLeft = pNode.subPos)
                    }
                }
            }
        }
    )
}

private fun buildFamilyTreeGraph(
    character: Character,
    people: List<Person>,
    ancestryLabel: String,
    ancestrySubtitles: Map<String, String>,
    youLabel: String,
    parentsLabel: String,
    yourGenLabel: String,
    childrenLabel: String,
    grandchildrenLabel: String,
    circleLabel: String,
    relationSubtitles: Map<String, String>,
    colStepPx: Float,
    bandGapPx: Float,
    padXPx: Float,
    padTopPx: Float,
    padBottomPx: Float,
    density: androidx.compose.ui.unit.Density
): FamilyTreeGraph {
    val parents = people.filter {
        it.relation == RelationType.MOTHER || it.relation == RelationType.FATHER
    }
    val spouses = people.filter { it.relation == RelationType.SPOUSE }
    val siblings = people.filter { it.relation == RelationType.SIBLING }
    val children = people.filter { it.relation == RelationType.CHILD }
    val grandchildren = people.filter { it.relation == RelationType.GRANDCHILD }
    val circle = people.filter {
        it.relation == RelationType.FRIEND ||
            it.relation == RelationType.BEST_FRIEND ||
            it.relation == RelationType.ENEMY
    }

    // Resolve designated Heir id (primary will beneficiary if valid, else eldest living child >= 18)
    val willPrimaryId = character.will
        ?.filterKeys { it != "charity" }
        ?.maxByOrNull { it.value }
        ?.takeIf { it.value > 0 }
        ?.key
    val primaryHeirId = children
        .firstOrNull { it.id == willPrimaryId && it.alive }
        ?.id
        ?: children.filter { it.alive && it.age >= 18 }.maxByOrNull { it.age }?.id
        ?: children.filter { it.alive }.maxByOrNull { it.age }?.id

    data class RowSpec(
        val band: TreeBand,
        val headerLabel: String?,
        val entries: List<TreeNodeLayout>
    )

    val parentNodesRaw = parents.map { p ->
        TreeNodeLayout(
            key = "p_${p.id}",
            person = p,
            name = p.name,
            subtitle = relationSubtitles[p.id].orEmpty(),
            band = TreeBand.PARENTS,
            centerX = 0f,
            centerY = 0f,
            bondLevel = p.relationshipLevel,
            alive = p.alive,
            isPlayer = false,
            isMarriedLink = false
        )
    }

    val halfSibs = siblings.size / 2
    val leftSibs = siblings.take(halfSibs)
    val rightSibs = siblings.drop(halfSibs)
    val youNodeTemplate = TreeNodeLayout(
        key = "player_root",
        person = null,
        name = character.name,
        subtitle = youLabel,
        band = TreeBand.YOUR_GEN,
        centerX = 0f,
        centerY = 0f,
        bondLevel = 100,
        alive = character.alive,
        isPlayer = true,
        isMarriedLink = false
    )
    val yourGenOrder = buildList {
        leftSibs.forEach { p ->
            add(
                TreeNodeLayout(
                    key = "s_${p.id}",
                    person = p,
                    name = p.name,
                    subtitle = relationSubtitles[p.id].orEmpty(),
                    band = TreeBand.YOUR_GEN,
                    centerX = 0f,
                    centerY = 0f,
                    bondLevel = p.relationshipLevel,
                    alive = p.alive,
                    isPlayer = false,
                    isMarriedLink = false
                )
            )
        }
        add(youNodeTemplate)
        spouses.forEach { p ->
            add(
                TreeNodeLayout(
                    key = "sp_${p.id}",
                    person = p,
                    name = p.name,
                    subtitle = relationSubtitles[p.id].orEmpty(),
                    band = TreeBand.YOUR_GEN,
                    centerX = 0f,
                    centerY = 0f,
                    bondLevel = p.relationshipLevel,
                    alive = p.alive,
                    isPlayer = false,
                    isMarriedLink = p.isMarried
                )
            )
        }
        rightSibs.forEach { p ->
            add(
                TreeNodeLayout(
                    key = "s_${p.id}",
                    person = p,
                    name = p.name,
                    subtitle = relationSubtitles[p.id].orEmpty(),
                    band = TreeBand.YOUR_GEN,
                    centerX = 0f,
                    centerY = 0f,
                    bondLevel = p.relationshipLevel,
                    alive = p.alive,
                    isPlayer = false,
                    isMarriedLink = false
                )
            )
        }
    }

    fun List<Person>.toChunkedRows(
        band: TreeBand,
        headerLabel: String,
        keyPrefix: String
    ): List<RowSpec> {
        if (isEmpty()) return emptyList()
        return chunked(TREE_COLS_PER_SUBROW).mapIndexed { chunkIdx, chunk ->
            RowSpec(
                band = band,
                headerLabel = if (chunkIdx == 0) headerLabel else null,
                entries = chunk.map { p ->
                    TreeNodeLayout(
                        key = "${keyPrefix}_${p.id}",
                        person = p,
                        name = p.name,
                        subtitle = relationSubtitles[p.id].orEmpty(),
                        band = band,
                        centerX = 0f,
                        centerY = 0f,
                        bondLevel = p.relationshipLevel,
                        alive = p.alive,
                        isPlayer = false,
                        isMarriedLink = false,
                        isHeir = (p.id == primaryHeirId)
                    )
                }
            )
        }
    }

    val rows = buildList {
        val sortedAncestors = character.ancestryHistory
            .distinctBy { it.generationNumber }
            .sortedBy { it.generationNumber }
        sortedAncestors.forEachIndexed { ancIdx, anc ->
            val key = "anc_${anc.generationNumber}"
            val sub = buildString {
                append(ancestrySubtitles[key] ?: "Gen ${anc.generationNumber}")
                anc.ageAtDeath?.let { append(" · Age $it") }
            }
            add(
                RowSpec(
                    band = TreeBand.ANCESTRY,
                    headerLabel = if (ancIdx == 0) ancestryLabel else null,
                    entries = listOf(
                        TreeNodeLayout(
                            key = key,
                            person = null,
                            name = anc.characterName,
                            subtitle = sub,
                            band = TreeBand.ANCESTRY,
                            centerX = 0f,
                            centerY = 0f,
                            bondLevel = 72,
                            alive = false,
                            isPlayer = false,
                            isMarriedLink = false
                        )
                    )
                )
            )
        }
        parentNodesRaw.chunked(TREE_COLS_PER_SUBROW).forEachIndexed { idx, chunk ->
            add(RowSpec(TreeBand.PARENTS, if (idx == 0) parentsLabel else null, chunk))
        }
        if (yourGenOrder.size <= 7) {
            add(RowSpec(TreeBand.YOUR_GEN, yourGenLabel, yourGenOrder))
        } else {
            val core = buildList {
                add(youNodeTemplate)
                spouses.forEach { p ->
                    add(
                        TreeNodeLayout(
                            key = "sp_${p.id}",
                            person = p,
                            name = p.name,
                            subtitle = relationSubtitles[p.id].orEmpty(),
                            band = TreeBand.YOUR_GEN,
                            centerX = 0f,
                            centerY = 0f,
                            bondLevel = p.relationshipLevel,
                            alive = p.alive,
                            isPlayer = false,
                            isMarriedLink = p.isMarried
                        )
                    )
                }
            }
            add(RowSpec(TreeBand.YOUR_GEN, yourGenLabel, core))
            addAll(siblings.toChunkedRows(TreeBand.YOUR_GEN, yourGenLabel, "s").mapIndexed { idx, spec ->
                if (idx == 0) spec.copy(headerLabel = null) else spec
            })
        }
        addAll(children.toChunkedRows(TreeBand.CHILDREN, childrenLabel, "c"))
        addAll(grandchildren.toChunkedRows(TreeBand.GRANDCHILDREN, grandchildrenLabel, "gc"))
        addAll(circle.toChunkedRows(TreeBand.CIRCLE, circleLabel, "ci"))
    }

    val maxRowCount = rows.maxOfOrNull { it.entries.size } ?: 1
    val widthPx = max(padXPx * 2f + maxRowCount * colStepPx, colStepPx * 3.5f)
    val heightPx = padTopPx + (rows.size * bandGapPx) + padBottomPx

    val placedNodes = mutableListOf<TreeNodeLayout>()
    val headers = mutableListOf<TreeBandHeader>()
    val headerGapAboveCenterPx = with(density) { 48.dp.toPx() }
    val bandPadTopPx = with(density) { 54.dp.toPx() }
    val bandPadBottomPx = with(density) { 74.dp.toPx() }
    var yCursor = padTopPx + with(density) { 22.dp.toPx() }

    rows.forEach { row ->
        val rowContentWidth = (row.entries.size - 1) * colStepPx
        val startX = (widthPx - rowContentWidth) / 2f
        val rowCenterX = startX + rowContentWidth / 2f
        row.headerLabel?.let { label ->
            val bandRowsCount = rows.count { it.band == row.band }.coerceAtLeast(1)
            headers.add(
                TreeBandHeader(
                    band = row.band,
                    label = label,
                    centerX = rowCenterX,
                    y = yCursor - headerGapAboveCenterPx,
                    minY = yCursor - bandPadTopPx,
                    maxY = yCursor + (bandRowsCount - 1) * bandGapPx + bandPadBottomPx
                )
            )
        }
        row.entries.forEachIndexed { colIdx, template ->
            placedNodes.add(
                template.copy(
                    centerX = startX + colIdx * colStepPx,
                    centerY = yCursor
                )
            )
        }
        yCursor += bandGapPx
    }

    val playerPlaced = placedNodes.first { it.isPlayer }
    val ancestryPlaced = placedNodes.filter { it.band == TreeBand.ANCESTRY }
    val parentPlaced = placedNodes.filter { it.band == TreeBand.PARENTS }
    val spousePlaced = placedNodes.filter { it.person?.relation == RelationType.SPOUSE }
    val siblingPlaced = placedNodes.filter { it.person?.relation == RelationType.SIBLING }
    val childPlaced = placedNodes.filter { it.band == TreeBand.CHILDREN }
    val grandchildPlaced = placedNodes.filter { it.band == TreeBand.GRANDCHILDREN }
    val circlePlaced = placedNodes.filter { it.band == TreeBand.CIRCLE }

    val ringHalfPx = with(density) { RING_RADIUS_DP.toPx() }
    val edges = mutableListOf<TreeEdge>()

    if (ancestryPlaced.isNotEmpty()) {
        for (i in 0 until ancestryPlaced.lastIndex) {
            val topAnc = ancestryPlaced[i]
            val nextAnc = ancestryPlaced[i + 1]
            edges.add(
                TreeEdge(
                    start = Offset(topAnc.centerX, topAnc.centerY + ringHalfPx),
                    end = Offset(nextAnc.centerX, nextAnc.centerY - ringHalfPx),
                    dashed = true,
                    bondLevel = 70,
                    aliveLink = false
                )
            )
        }
        val lastAnc = ancestryPlaced.last()
        if (parentPlaced.isNotEmpty()) {
            parentPlaced.forEach { par ->
                edges.add(
                    TreeEdge(
                        start = Offset(lastAnc.centerX, lastAnc.centerY + ringHalfPx),
                        end = Offset(par.centerX, par.centerY - ringHalfPx),
                        dashed = true,
                        bondLevel = 65,
                        aliveLink = par.alive
                    )
                )
            }
        } else {
            edges.add(
                TreeEdge(
                    start = Offset(lastAnc.centerX, lastAnc.centerY + ringHalfPx),
                    end = Offset(playerPlaced.centerX, playerPlaced.centerY - ringHalfPx),
                    dashed = true,
                    bondLevel = 70,
                    aliveLink = playerPlaced.alive
                )
            )
        }
    }

    if (parentPlaced.isNotEmpty()) {
        val parentY = parentPlaced.first().centerY
        val parentCenterX = if (parentPlaced.size >= 2) {
            val leftP = parentPlaced.minBy { it.centerX }
            val rightP = parentPlaced.maxBy { it.centerX }
            edges.add(
                TreeEdge(
                    start = Offset(leftP.centerX + ringHalfPx, parentY),
                    end = Offset(rightP.centerX - ringHalfPx, parentY),
                    bondLevel = ((leftP.bondLevel + rightP.bondLevel) / 2),
                    aliveLink = leftP.alive && rightP.alive
                )
            )
            (leftP.centerX + rightP.centerX) / 2f
        } else {
            parentPlaced.first().centerX
        }

        val childTargets = buildList {
            add(playerPlaced)
            addAll(siblingPlaced)
        }
        val avgParentBond = parentPlaced.map { it.bondLevel }.average().toInt()
        val anyParentAlive = parentPlaced.any { it.alive }
        val busY = parentY + bandGapPx * 0.45f
        edges.add(
            TreeEdge(
                start = Offset(parentCenterX, parentY + ringHalfPx),
                end = Offset(parentCenterX, busY),
                bondLevel = avgParentBond,
                aliveLink = anyParentAlive
            )
        )
        childTargets.forEach { target ->
            edges.add(
                TreeEdge(
                    start = Offset(parentCenterX, busY),
                    end = Offset(target.centerX, target.centerY - ringHalfPx),
                    bondLevel = if (target.isPlayer) avgParentBond else target.bondLevel,
                    aliveLink = target.alive && anyParentAlive
                )
            )
        }
    }

    val primarySpouse = spousePlaced.firstOrNull()
    spousePlaced.forEach { sp ->
        val leftX = minOf(playerPlaced.centerX, sp.centerX) + ringHalfPx
        val rightX = maxOf(playerPlaced.centerX, sp.centerX) - ringHalfPx
        if (rightX > leftX) {
            edges.add(
                TreeEdge(
                    start = Offset(leftX, playerPlaced.centerY),
                    end = Offset(rightX, playerPlaced.centerY),
                    dashed = !sp.isMarriedLink,
                    warmSpouse = true,
                    hasSpouseGlyph = true,
                    bondLevel = sp.bondLevel,
                    aliveLink = sp.alive
                )
            )
        }
    }

    if (childPlaced.isNotEmpty()) {
        val unionX = if (primarySpouse != null) {
            (playerPlaced.centerX + primarySpouse.centerX) / 2f
        } else {
            playerPlaced.centerX
        }
        val unionY = if (primarySpouse != null) playerPlaced.centerY else playerPlaced.centerY + ringHalfPx
        val busY = playerPlaced.centerY + bandGapPx * 0.48f
        edges.add(
            TreeEdge(
                start = Offset(unionX, unionY),
                end = Offset(unionX, busY),
                warmSpouse = primarySpouse != null,
                bondLevel = primarySpouse?.bondLevel ?: 85,
                isChildBranch = true
            )
        )
        childPlaced.forEach { ch ->
            edges.add(
                TreeEdge(
                    start = Offset(unionX, busY),
                    end = Offset(ch.centerX, ch.centerY - ringHalfPx),
                    bondLevel = ch.bondLevel,
                    aliveLink = ch.alive,
                    isChildBranch = true
                )
            )
        }
    }

    if (grandchildPlaced.isNotEmpty() && childPlaced.isNotEmpty()) {
        val lastChildY = childPlaced.maxOf { it.centerY }
        val childrenBottomRow = childPlaced.filter { abs(it.centerY - lastChildY) < 4f }
        val sourceX = childrenBottomRow.map { it.centerX }.average().toFloat()
        val firstGcRow = grandchildPlaced.filter { abs(it.centerY - grandchildPlaced.first().centerY) < 4f }
        val busY = lastChildY + bandGapPx * 0.46f
        edges.add(TreeEdge(Offset(sourceX, lastChildY + ringHalfPx), Offset(sourceX, busY), isChildBranch = true))
        firstGcRow.forEach { gc ->
            edges.add(
                TreeEdge(
                    start = Offset(sourceX, busY),
                    end = Offset(gc.centerX, gc.centerY - ringHalfPx),
                    bondLevel = gc.bondLevel,
                    aliveLink = gc.alive,
                    isChildBranch = true
                )
            )
        }
    }

    if (circlePlaced.isNotEmpty()) {
        val firstCircleY = circlePlaced.minOf { it.centerY }
        val anchorX = playerPlaced.centerX
        val busY = firstCircleY - bandGapPx * 0.42f
        val startY = if (grandchildPlaced.isNotEmpty()) {
            grandchildPlaced.maxOf { it.centerY } + ringHalfPx
        } else if (childPlaced.isNotEmpty()) {
            childPlaced.maxOf { it.centerY } + ringHalfPx
        } else {
            playerPlaced.centerY + ringHalfPx
        }
        edges.add(TreeEdge(Offset(anchorX, startY), Offset(anchorX, busY), dashed = true))
        val firstCircleRow = circlePlaced.filter { abs(it.centerY - firstCircleY) < 4f }
        firstCircleRow.forEach { node ->
            edges.add(
                TreeEdge(
                    start = Offset(anchorX, busY),
                    end = Offset(node.centerX, node.centerY - ringHalfPx),
                    dashed = true,
                    bondLevel = node.bondLevel,
                    aliveLink = node.alive
                )
            )
        }
    }

    return FamilyTreeGraph(
        widthPx = widthPx,
        heightPx = heightPx,
        widthDp = with(density) { widthPx.toDp() },
        heightDp = with(density) { heightPx.toDp() },
        playerCenterX = playerPlaced.centerX,
        playerCenterY = playerPlaced.centerY,
        childrenStartY = playerPlaced.centerY,
        nodes = placedNodes,
        edges = edges,
        headers = headers
    )
}
