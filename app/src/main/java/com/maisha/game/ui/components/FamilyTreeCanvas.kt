package com.maisha.game.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
import com.maisha.game.ui.avatar.ExpressionResolver
import com.maisha.game.ui.avatar.rememberCachedAvatarBitmap
import com.maisha.game.ui.kit.EmptyState
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import kotlin.math.max
import kotlin.math.roundToInt

private const val TREE_COLS_PER_SUBROW = 5
private val NODE_COL_STEP_DP = 130.dp
private val ROW_BAND_GAP_DP = 138.dp
private val TREE_PADDING_X_DP = 72.dp
private val TREE_PADDING_TOP_DP = 44.dp
private val TREE_PADDING_BOTTOM_DP = 48.dp
private val AVATAR_DIAMETER_DP = 52.dp
private val RING_RADIUS_DP = 29.dp

private enum class TreeBand {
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
    val isMarriedLink: Boolean
)

@Immutable
private data class TreeEdge(
    val start: Offset,
    val end: Offset,
    val dashed: Boolean = false,
    val warmSpouse: Boolean = false,
    val hasSpouseGlyph: Boolean = false
)

@Immutable
private data class TreeBandHeader(
    val label: String,
    val centerX: Float,
    val y: Float
)

@Immutable
private data class FamilyTreeGraph(
    val widthPx: Float,
    val heightPx: Float,
    val widthDp: Dp,
    val heightDp: Dp,
    val playerCenterX: Float,
    val playerCenterY: Float,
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
 * Pannable Canvas-rendered generational family tree.
 *
 * Pre-renders every avatar once via [rememberCachedAvatarBitmap] (`AvatarBitmapCache`) and
 * builds all geometry, circle clip paths, grayscale filters, and measured text layouts inside
 * `drawWithCache`. Panning updates only a single `graphicsLayer` offset with zero recomposition
 * or `DrawScope` allocations per frame, keeping 30+ node trees smooth on `PerformanceTier.LOW`.
 */
@Composable
fun FamilyTreeCanvas(
    character: Character,
    people: List<Person>,
    onMemberClick: (Person) -> Unit,
    modifier: Modifier = Modifier
) {
    if (people.isEmpty()) {
        EmptyState(
            title = stringResource(R.string.family_tree_empty_title),
            body = stringResource(R.string.family_tree_empty_body),
            icon = AppIcons.TreeView,
            tone = Tone.INFO,
            modifier = modifier.fillMaxWidth()
        )
        return
    }

    val tokens = MaishaKitTheme.tokens
    val density = LocalDensity.current
    val avatarSizePx = remember(density) { with(density) { AVATAR_DIAMETER_DP.roundToPx() } }

    val parentsLabel = stringResource(R.string.family_tree_parents_gen)
    val yourGenLabel = stringResource(R.string.family_tree_your_gen)
    val childrenLabel = stringResource(R.string.family_tree_children_gen)
    val grandchildrenLabel = stringResource(R.string.family_tree_grandchildren_gen)
    val circleLabel = stringResource(R.string.family_tree_circle_gen)
    val youLabel = stringResource(R.string.family_tree_you)
    val deceasedSuffix = stringResource(R.string.family_tree_deceased_suffix)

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

    // Resolve cached ImageBitmaps cleanly once per avatar/expression/stage (0 DrawScope allocs on pan)
    val nodeEntries: List<NodeRenderEntry> = graph.nodes.map { node ->
        val p = node.person
        val config = p?.avatarConfig ?: character.avatarConfig
        val age = p?.age ?: character.age
        val expression = if (p != null) {
            if (!p.alive) Expression.NEUTRAL else ExpressionResolver.resolvePersonExpression(p)
        } else {
            ExpressionResolver.resolveExpression(character, null)
        }
        val bmp = rememberCachedAvatarBitmap(
            config = config,
            age = age,
            expression = expression,
            sizePx = avatarSizePx
        )
        val cd = when {
            p == null -> "${character.name}, $youLabel"
            !p.alive -> stringResource(R.string.family_tree_deceased_cd, p.name, node.subtitle)
            else -> stringResource(R.string.family_tree_node_cd, p.name, node.subtitle, p.relationshipLevel)
        }
        NodeRenderEntry(
            node = node,
            bitmap = bmp,
            accessibilityLabel = cd
        )
    }

    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var panOffset by remember(graph.playerCenterX, viewportSize.width, graph.heightPx) {
        val initialX = if (viewportSize.width > 0) {
            (viewportSize.width / 2f - graph.playerCenterX)
        } else 0f
        val minX = if (viewportSize.width > 0) -(graph.widthPx - viewportSize.width).coerceAtLeast(0f) else 0f
        mutableStateOf(Offset(initialX.coerceIn(minX, 0f), 0f))
    }

    fun clampPan(raw: Offset, vp: IntSize): Offset {
        if (vp.width <= 0 || vp.height <= 0) return raw
        val minX = -(graph.widthPx - vp.width).coerceAtLeast(0f) - 24f
        val maxX = 24f
        val minY = -(graph.heightPx - vp.height).coerceAtLeast(0f) - 24f
        val maxY = 16f
        return Offset(
            x = raw.x.coerceIn(minX, maxX),
            y = raw.y.coerceIn(minY, maxY)
        )
    }

    val grayscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    val textMeasurer = rememberTextMeasurer()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.family_tree_hint),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.inkSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            TagChip(
                label = stringResource(R.string.family_tree_center_btn),
                tone = Tone.INFO,
                leadingIcon = AppIcons.TreeView,
                onClick = {
                    val targetX = if (viewportSize.width > 0) {
                        viewportSize.width / 2f - graph.playerCenterX
                    } else 0f
                    panOffset = clampPan(Offset(targetX, 0f), viewportSize)
                }
            )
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
                        panOffset = clampPan(panOffset, newSize)
                    }
                    .pointerInput(graph.widthPx, graph.heightPx, viewportSize) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            panOffset = clampPan(panOffset + dragAmount, viewportSize)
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
                        }
                ) {
                    TreeCanvasSurface(
                        graph = graph,
                        nodeEntries = nodeEntries,
                        grayscaleFilter = grayscaleFilter,
                        textMeasurer = textMeasurer,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Clickable accessible node overlays anchored in the same hardware-translated layer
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
            }
        }
    }
}

@Composable
private fun TreeCanvasSurface(
    graph: FamilyTreeGraph,
    nodeEntries: List<NodeRenderEntry>,
    grayscaleFilter: ColorFilter,
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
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
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            val pillHeight = 20.dp.toPx()
            val pillHalfWidth = 58.dp.toPx()
            val badgeOffsetDist = ringRadius * 0.72f
            val badgeRadius = 8.dp.toPx()
            val ringDiameter = ringRadius * 2f
            val labelPillCorner = CornerRadius(8.dp.toPx(), 8.dp.toPx())

            // Pre-build clip paths, neutral deceased diamond paths, and TextLayoutResults once
            val headerLayouts: List<Pair<TreeBandHeader, TextLayoutResult>> = graph.headers.map { header ->
                header to textMeasurer.measure(
                    text = header.label.uppercase(),
                    style = bandLabelStyle,
                    maxLines = 1
                )
            }

            class PreparedNode(
                val entry: NodeRenderEntry,
                val ringTopLeft: Offset,
                val ringRectSize: Size,
                val avatarDstOffset: IntOffset,
                val circleClipPath: Path,
                val diamondPath: Path?,
                val markerDashStart: Offset?,
                val markerDashEnd: Offset?,
                val ringColor: Color,
                val sweepDeg: Float,
                val pillTopLeft: Offset,
                val pillSize: Size,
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
                val diamondPath = if (!node.alive) {
                    val mx = center.x + badgeOffsetDist
                    val my = center.y + badgeOffsetDist
                    val dr = badgeRadius
                    Path().apply {
                        moveTo(mx, my - dr)
                        lineTo(mx + dr, my)
                        lineTo(mx, my + dr)
                        lineTo(mx - dr, my)
                        close()
                    }
                } else null
                val dashStart = if (!node.alive) {
                    Offset(center.x + badgeOffsetDist - badgeRadius * 0.42f, center.y + badgeOffsetDist)
                } else null
                val dashEnd = if (!node.alive) {
                    Offset(center.x + badgeOffsetDist + badgeRadius * 0.42f, center.y + badgeOffsetDist)
                } else null

                val ringColor = when {
                    node.isPlayer -> tokens.brand.accent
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
                    diamondPath = diamondPath,
                    markerDashStart = dashStart,
                    markerDashEnd = dashEnd,
                    ringColor = ringColor,
                    sweepDeg = sweepDeg,
                    pillTopLeft = Offset(center.x - pillHalfWidth, nameY - 2.dp.toPx()),
                    pillSize = Size(pillHalfWidth * 2f, nameLayout.size.height + subLayout.size.height + pillHeight * 0.25f),
                    nameLayout = nameLayout,
                    namePos = Offset(center.x - nameLayout.size.width / 2f, nameY),
                    subLayout = subLayout,
                    subPos = Offset(center.x - subLayout.size.width / 2f, subY)
                )
            }

            // Spouse union diamond paths pre-allocated outside onDrawBehind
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

            onDrawBehind {
                // 1. Subtle generation label headers centered above each row
                headerLayouts.forEach { (header, layout) ->
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(
                            x = (header.centerX - layout.size.width / 2f).coerceAtLeast(10f),
                            y = header.y
                        )
                    )
                }

                // 2. Orthogonal/spouse tree links
                graph.edges.forEach { edge ->
                    val edgeColor = if (edge.warmSpouse) tokens.warm.accent else tokens.hairline
                    drawLine(
                        color = edgeColor,
                        start = edge.start,
                        end = edge.end,
                        strokeWidth = if (edge.warmSpouse) edgeStrokeWidth * 1.4f else edgeStrokeWidth,
                        cap = StrokeCap.Round,
                        pathEffect = if (edge.dashed) dashEffect else null
                    )
                }
                unionDiamonds.forEach { (_, path) ->
                    drawPath(path = path, color = tokens.surface)
                    drawPath(path = path, color = tokens.warm.accent, style = trackStroke)
                }

                // 3. Cached avatar nodes + bond rings + neutral deceased markers
                preparedNodes.forEach { pNode ->
                    val node = pNode.entry.node
                    val center = Offset(node.centerX, node.centerY)

                    // Backing surface circle behind avatar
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

                    // Bond track ring + colored progress arc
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

                    // Neutral memorial marker for deceased relatives (zero emoji, zero religious symbol)
                    if (pNode.diamondPath != null && pNode.markerDashStart != null && pNode.markerDashEnd != null) {
                        drawPath(path = pNode.diamondPath, color = tokens.muted.container)
                        drawPath(path = pNode.diamondPath, color = tokens.inkSecondary, style = trackStroke)
                        drawLine(
                            color = tokens.inkSecondary,
                            start = pNode.markerDashStart,
                            end = pNode.markerDashEnd,
                            strokeWidth = edgeStrokeWidth,
                            cap = StrokeCap.Round
                        )
                    }

                    // Crisp name & role label backdrop + pre-measured text
                    drawRoundRect(
                        color = tokens.surface.copy(alpha = if (node.alive) 0.92f else 0.72f),
                        topLeft = pNode.pillTopLeft,
                        size = pNode.pillSize,
                        cornerRadius = labelPillCorner
                    )
                    drawText(textLayoutResult = pNode.nameLayout, topLeft = pNode.namePos)
                    drawText(textLayoutResult = pNode.subLayout, topLeft = pNode.subPos)
                }
            }
        }
    )
}

private fun buildFamilyTreeGraph(
    character: Character,
    people: List<Person>,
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

    // Build generation sub-rows (at most TREE_COLS_PER_SUBROW per sub-row so large rosters pan X & Y cleanly)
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
                        isMarriedLink = false
                    )
                }
            )
        }
    }

    val rows = buildList {
        parentNodesRaw.chunked(TREE_COLS_PER_SUBROW).forEachIndexed { idx, chunk ->
            add(RowSpec(TreeBand.PARENTS, if (idx == 0) parentsLabel else null, chunk))
        }
        // Keep Player + Spouse contiguous when wrapping siblings across rows if huge
        if (yourGenOrder.size <= 7) {
            add(RowSpec(TreeBand.YOUR_GEN, yourGenLabel, yourGenOrder))
        } else {
            // Core You + Spouse row first, siblings in extra peer row above/below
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
    var yCursor = padTopPx + with(density) { 22.dp.toPx() }

    rows.forEach { row ->
        val rowContentWidth = (row.entries.size - 1) * colStepPx
        val startX = (widthPx - rowContentWidth) / 2f
        val rowCenterX = startX + rowContentWidth / 2f
        row.headerLabel?.let { label ->
            headers.add(
                TreeBandHeader(
                    label = label,
                    centerX = rowCenterX,
                    y = yCursor - headerGapAboveCenterPx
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
    val parentPlaced = placedNodes.filter { it.band == TreeBand.PARENTS }
    val spousePlaced = placedNodes.filter { it.person?.relation == RelationType.SPOUSE }
    val siblingPlaced = placedNodes.filter { it.person?.relation == RelationType.SIBLING }
    val childPlaced = placedNodes.filter { it.band == TreeBand.CHILDREN }
    val grandchildPlaced = placedNodes.filter { it.band == TreeBand.GRANDCHILDREN }
    val circlePlaced = placedNodes.filter { it.band == TreeBand.CIRCLE }

    val ringHalfPx = with(density) { RING_RADIUS_DP.toPx() }
    val edges = mutableListOf<TreeEdge>()

    // Parents co-parent bar & drop to Player / Siblings
    if (parentPlaced.isNotEmpty()) {
        val parentY = parentPlaced.first().centerY
        val parentCenterX = if (parentPlaced.size >= 2) {
            val leftP = parentPlaced.minBy { it.centerX }
            val rightP = parentPlaced.maxBy { it.centerX }
            edges.add(
                TreeEdge(
                    start = Offset(leftP.centerX + ringHalfPx, parentY),
                    end = Offset(rightP.centerX - ringHalfPx, parentY)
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
        val busY = parentY + bandGapPx * 0.45f
        edges.add(TreeEdge(Offset(parentCenterX, parentY + ringHalfPx), Offset(parentCenterX, busY)))

        val minTargetX = childTargets.minOf { it.centerX }
        val maxTargetX = childTargets.maxOf { it.centerX }
        edges.add(TreeEdge(Offset(minOf(parentCenterX, minTargetX), busY), Offset(maxOf(parentCenterX, maxTargetX), busY)))
        childTargets.forEach { target ->
            edges.add(TreeEdge(Offset(target.centerX, busY), Offset(target.centerX, target.centerY - ringHalfPx)))
        }
    }

    // Spouse links directly to Player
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
                    hasSpouseGlyph = true
                )
            )
        }
    }

    // Children branching below You + Spouse union midpoint
    if (childPlaced.isNotEmpty()) {
        val unionX = if (primarySpouse != null) {
            (playerPlaced.centerX + primarySpouse.centerX) / 2f
        } else {
            playerPlaced.centerX
        }
        val unionY = if (primarySpouse != null) playerPlaced.centerY else playerPlaced.centerY + ringHalfPx
        val busY = playerPlaced.centerY + bandGapPx * 0.52f
        edges.add(TreeEdge(Offset(unionX, unionY), Offset(unionX, busY), warmSpouse = primarySpouse != null))

        val firstRowChildren = childPlaced.filter { kotlin.math.abs(it.centerY - childPlaced.first().centerY) < 4f }
        val minChildX = firstRowChildren.minOf { it.centerX }
        val maxChildX = firstRowChildren.maxOf { it.centerX }
        edges.add(TreeEdge(Offset(minOf(unionX, minChildX), busY), Offset(maxOf(unionX, maxChildX), busY)))
        firstRowChildren.forEach { ch ->
            edges.add(TreeEdge(Offset(ch.centerX, busY), Offset(ch.centerX, ch.centerY - ringHalfPx)))
        }
    }

    // Grandchildren branching from Children band midpoint
    if (grandchildPlaced.isNotEmpty() && childPlaced.isNotEmpty()) {
        val lastChildY = childPlaced.maxOf { it.centerY }
        val childrenBottomRow = childPlaced.filter { kotlin.math.abs(it.centerY - lastChildY) < 4f }
        val sourceX = childrenBottomRow.map { it.centerX }.average().toFloat()
        val firstGcRow = grandchildPlaced.filter { kotlin.math.abs(it.centerY - grandchildPlaced.first().centerY) < 4f }
        val busY = lastChildY + bandGapPx * 0.50f
        edges.add(TreeEdge(Offset(sourceX, lastChildY + ringHalfPx), Offset(sourceX, busY)))
        val minGcX = firstGcRow.minOf { it.centerX }
        val maxGcX = firstGcRow.maxOf { it.centerX }
        edges.add(TreeEdge(Offset(minOf(sourceX, minGcX), busY), Offset(maxOf(sourceX, maxGcX), busY)))
        firstGcRow.forEach { gc ->
            edges.add(TreeEdge(Offset(gc.centerX, busY), Offset(gc.centerX, gc.centerY - ringHalfPx)))
        }
    }

    // Subtle dotted connector to Social Circle header band when no direct descendants above
    if (circlePlaced.isNotEmpty()) {
        val firstCircleY = circlePlaced.minOf { it.centerY }
        val anchorX = playerPlaced.centerX
        val busY = firstCircleY - bandGapPx * 0.44f
        val startY = if (grandchildPlaced.isNotEmpty()) {
            grandchildPlaced.maxOf { it.centerY } + ringHalfPx
        } else if (childPlaced.isNotEmpty()) {
            childPlaced.maxOf { it.centerY } + ringHalfPx
        } else {
            playerPlaced.centerY + ringHalfPx
        }
        edges.add(TreeEdge(Offset(anchorX, startY), Offset(anchorX, busY), dashed = true))
        val firstCircleRow = circlePlaced.filter { kotlin.math.abs(it.centerY - firstCircleY) < 4f }
        val minCX = firstCircleRow.minOf { it.centerX }
        val maxCX = firstCircleRow.maxOf { it.centerX }
        edges.add(TreeEdge(Offset(minOf(anchorX, minCX), busY), Offset(maxOf(anchorX, maxCX), busY), dashed = true))
        firstCircleRow.forEach { node ->
            edges.add(TreeEdge(Offset(node.centerX, busY), Offset(node.centerX, node.centerY - ringHalfPx), dashed = true))
        }
    }

    return FamilyTreeGraph(
        widthPx = widthPx,
        heightPx = heightPx,
        widthDp = with(density) { widthPx.toDp() },
        heightDp = with(density) { heightPx.toDp() },
        playerCenterX = playerPlaced.centerX,
        playerCenterY = playerPlaced.centerY,
        nodes = placedNodes,
        edges = edges,
        headers = headers
    )
}
