// app/src/main/java/com/maisha/game/ui/components/AppLoadingIndicator.kt
package com.maisha.game.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maisha.game.ui.kit.Skeleton
import com.maisha.game.ui.kit.SkeletonCard
import com.maisha.game.ui.theme.Tone

/**
 * Branded loading indicator backed by [JuaMascot] (or calm [Skeleton] shimmer bars alone when
 * [showMascot] is false during mourning/transition states), eliminating bare system spinners.
 */
@Composable
fun AppLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    showMascot: Boolean = true,
    includeSkeletonList: Boolean = false
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (showMascot) {
            JuaMascot(
                pose = JuaPose.IDLE,
                size = size
            )
        }
        Skeleton(
            modifier = Modifier
                .width((size * 2.2f).coerceAtLeast(88.dp))
                .height(8.dp),
            cornerRadius = 99.dp,
            tone = Tone.WARM
        )
        if (includeSkeletonList) {
            Spacer(modifier = Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                repeat(3) {
                    SkeletonCard(modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}
