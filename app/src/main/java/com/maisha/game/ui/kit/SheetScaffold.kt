package com.maisha.game.ui.kit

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.MaishaRadius
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.containerTransformSheetEntrance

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
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val inheritedDensity = LocalDensity.current
    val inheritedLayoutDirection = LocalLayoutDirection.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.surface,
        contentColor = tokens.inkPrimary,
        scrimColor = tokens.scrim,
        shape = RoundedCornerShape(topStart = MaishaRadius.sheet, topEnd = MaishaRadius.sheet),
        dragHandle = { KitSheetDragHandle() },
        modifier = modifier
    ) {
        CompositionLocalProvider(
            LocalDensity provides inheritedDensity,
            LocalLayoutDirection provides inheritedLayoutDirection
        ) {
            SheetScaffoldContent(
                title = title,
                onDismiss = onDismiss,
                subtitle = subtitle,
                leadingIcon = leadingIcon,
                tone = tone,
                bottomBar = bottomBar,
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
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val toneColors = tokens.resolve(tone)
    val scrollState = rememberScrollState()
    val closeCd = stringResource(R.string.btn_close)
    val reducedMotion = LocalReducedMotion.current
    var entered by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(reducedMotion) {
        entered = true
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .containerTransformSheetEntrance(visible = entered)
            .background(tokens.surface)
            .heightIn(max = 640.dp)
            .imePadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (leadingIcon != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(toneColors.container),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = toneColors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = closeCd }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = closeCd,
                    tint = tokens.inkSecondary
                )
            }
        }

        HorizontalDivider(thickness = 1.dp, color = tokens.hairline)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp),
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
