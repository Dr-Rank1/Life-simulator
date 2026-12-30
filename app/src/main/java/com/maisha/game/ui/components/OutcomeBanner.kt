package com.maisha.game.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.OutcomeBannerPalette
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney
import kotlin.math.abs
import kotlinx.coroutines.delay

/**
 * Result of a just-resolved life-event choice. Shown as a transient [OutcomeBanner] so players
 * never have to leave the scene (or tap "Continue") just to acknowledge what happened.
 */
@Immutable
data class OutcomeNotice(
    val id: Long,
    val choiceLabel: String,
    val text: String,
    val moneyDelta: Int,
    val tone: Tone,
    val countryCode: String
)

/** Reading time scaled to the amount of copy, bounded so it never lingers or flashes. */
internal fun outcomeReadMillis(text: String): Long =
    (2600L + text.length * 28L).coerceIn(3200L, 7000L)

/**
 * Compact, auto-dismissing outcome toast. Slides/fades in with a spring, auto-dismisses after a
 * reading-time delay, and can be dismissed immediately with a tap.
 */
@Composable
fun OutcomeBanner(
    notice: OutcomeNotice,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val reducedMotion = LocalReducedMotion.current
    val colors = tokens.resolve(notice.tone)
    var entered by remember(notice.id) { mutableStateOf(false) }
    val enter by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "outcomeBannerEnter"
    )
    var progressTarget by remember(notice.id) { mutableStateOf(1f) }
    val progress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else outcomeReadMillis(notice.text).toInt(),
            easing = androidx.compose.animation.core.LinearEasing
        ),
        label = "outcomeBannerProgress"
    )
    LaunchedEffect(notice.id) {
        entered = true
        progressTarget = 0f
        delay(outcomeReadMillis(notice.text))
        onDismiss()
    }

    val bannerBg = if (tokens.isDark) tokens.surfaceElevated else tokens.inkPrimary
    val bannerInk = if (tokens.isDark) tokens.inkPrimary else tokens.canvas

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bannerBg,
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = enter.coerceIn(0f, 1f)
                translationY = (1f - enter) * 36.dp.toPx()
                val s = 0.94f + 0.06f * enter
                scaleX = s
                scaleY = s
            }
            .semantics { liveRegion = LiveRegionMode.Polite }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier.padding(top = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (notice.moneyDelta > 0) {
                        com.maisha.game.ui.theme.LottieCoinBurst(
                            triggerKey = notice.id,
                            modifier = Modifier.width(34.dp).height(34.dp)
                        )
                    } else if (notice.tone == Tone.POSITIVE) {
                        com.maisha.game.ui.theme.LottieSparkleBurst(
                            triggerKey = notice.id,
                            modifier = Modifier.width(30.dp).height(30.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(colors.accent)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = notice.choiceLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = bannerInk.copy(alpha = 0.66f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = notice.text,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = bannerInk,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (notice.moneyDelta != 0) {
                    val positive = notice.moneyDelta > 0
                    val sign = if (positive) "+" else "-"
                    Text(
                        text = sign + formatMoney(abs(notice.moneyDelta), notice.countryCode),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (positive) OutcomeBannerPalette.Gain else OutcomeBannerPalette.Loss,
                        maxLines = 1
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(2.5.dp)
                    .background(colors.accent.copy(alpha = 0.85f))
            )
        }
    }
}
