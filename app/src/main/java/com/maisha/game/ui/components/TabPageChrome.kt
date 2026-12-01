package com.maisha.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.ui.theme.EmeraldCash
import com.maisha.game.ui.theme.Hairline
import com.maisha.game.ui.theme.HeroForestEnd
import com.maisha.game.ui.theme.HeroForestStart
import com.maisha.game.ui.theme.HeroGoldBadge
import com.maisha.game.ui.theme.InkSecondary
import com.maisha.game.ui.theme.PaperWhite

/** Other tabs: Forest emerald game hero header with bright cash pill. */
@Composable
@Suppress("UNUSED_PARAMETER")
fun TabPageHero(
    title: String,
    subtitle: String,
    primaryChip: String,
    secondaryChip: String? = null,
    tertiaryChip: String? = null
) {
    val heroArtwork = CardArtworkCatalog.forActionTopic(title)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(HeroForestStart, HeroForestEnd)
                )
            )
    ) {
        FadingCardArtwork(
            drawableName = heroArtwork,
            maxAlpha = 0.22f,
            scale = 1.12f,
            leftFadeEndFraction = 0.42f,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .matchParentSize()
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0x330F172A),
                border = BorderStroke(1.dp, HeroGoldBadge.copy(alpha = 0.45f))
            ) {
                Text(
                    text = primaryChip,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = HeroGoldBadge,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
fun CategoryFilterChipRow(
    labels: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        labels.forEachIndexed { index, label ->
            val active = selectedIndex == index
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) Color.White else InkSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (active) EmeraldCash else PaperWhite)
                    .border(1.dp, if (active) Color.Transparent else Hairline, RoundedCornerShape(99.dp))
                    .clickable { onSelected(index) }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }
    }
}
