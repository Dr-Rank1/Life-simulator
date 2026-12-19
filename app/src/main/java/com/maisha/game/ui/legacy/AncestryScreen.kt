// app/src/main/java/com/maisha/game/ui/legacy/AncestryScreen.kt
package com.maisha.game.ui.legacy

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.HeirloomLoreCatalog
import com.maisha.game.data.model.AncestryEntry
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.computeCharacterNetWorth
import com.maisha.game.domain.AncestryHistoryCap
import com.maisha.game.domain.DynastyHallAnalyzer
import com.maisha.game.domain.DynastyRecordLeader
import com.maisha.game.domain.DynastyScore
import com.maisha.game.domain.FamilyRecordsSummary
import com.maisha.game.ui.components.CountryFlag
import com.maisha.game.ui.components.EmptyStateCard
import com.maisha.game.ui.components.FamilyCrestHeaderCard
import com.maisha.game.ui.components.PersonAvatar
import com.maisha.game.ui.components.TraitUiHelper
import com.maisha.game.ui.components.heirloomBuffRes
import com.maisha.game.ui.illustrations.EmptyStateIllustration
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SectionHeader
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalMaishaFontFamily
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney

/**
 * Hall of Generations: evolving Family Crest heraldry, Family Records trio,
 * Family Estate & Heirloom vault, and chronological lineage timeline.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AncestryScreen(
    character: Character,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val sortedAncestors = remember(character.ancestryHistory) {
        character.ancestryHistory.sortedBy { it.generationNumber }
    }
    val currentNetWorth = remember(character) { computeCharacterNetWorth(character) }
    val records = remember(character, currentNetWorth) {
        DynastyHallAnalyzer.summarizeRecords(character, currentNetWorth)
    }
    val vaultAssets = remember(character.assets) {
        character.assets.filter { it.isPreservedAcrossGenerations() }
    }
    val showFounderOnlyNotice = sortedAncestors.isEmpty() && character.generationNumber <= 1
    val historyTruncated = (character.generationNumber - 1) > sortedAncestors.size &&
        (character.generationNumber - 1) > AncestryHistoryCap.MAX_ENTRIES

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        containerColor = tokens.canvas,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.ancestry_hall_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontFamily = LocalMaishaFontFamily.current,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.content_desc_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tokens.surface,
                    titleContentColor = tokens.inkPrimary,
                    navigationIconContentColor = tokens.inkPrimary
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "ancestry_crest_header") {
                Spacer(modifier = Modifier.height(4.dp))
                FamilyCrestHeaderCard(character = character)
            }

            item(key = "ancestry_score_header") {
                DynastyScoreHeader(character = character, netWorth = currentNetWorth)
            }

            item(key = "ancestry_records_panel") {
                FamilyRecordsPanel(
                    records = records,
                    countryCode = character.countryCode
                )
            }

            item(key = "ancestry_vault_panel") {
                FamilyVaultPanel(
                    vaultAssets = vaultAssets,
                    countryCode = character.countryCode
                )
            }

            item(key = "ancestry_timeline_heading") {
                SectionHeader(
                    title = stringResource(R.string.screen_family_heritage),
                    subtitle = stringResource(R.string.ancestry_timeline_subtitle),
                    icon = AppIcons.Timeline,
                    tone = Tone.BRAND
                )
            }

            if (historyTruncated) {
                item(key = "ancestry_truncated_notice") {
                    Text(
                        text = stringResource(
                            R.string.ancestry_history_truncated,
                            AncestryHistoryCap.MAX_ENTRIES
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                }
            }

            itemsIndexed(
                sortedAncestors,
                key = { idx, entry -> "${entry.generationNumber}-${entry.characterName}-$idx" }
            ) { _, entry ->
                AncestorTimelineCard(
                    entry = entry,
                    countryCode = character.countryCode
                )
                TimelineConnector()
            }

            item(key = "ancestry_current_character") {
                CurrentCharacterTimelineCard(character = character)
            }

            if (showFounderOnlyNotice) {
                item(key = "ancestry_founder_note") {
                    EmptyStateCard(
                        illustration = EmptyStateIllustration.FAMILY,
                        title = stringResource(R.string.empty_ancestry_title),
                        message = stringResource(R.string.empty_ancestry_message)
                    )
                }
            }

            item(key = "ancestry_bottom_spacer") {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun DynastyScoreHeader(character: Character, netWorth: Int) {
    val tokens = MaishaKitTheme.tokens
    val breakdown = DynastyScore.calculate(character, netWorth)
    val titleRes = when (breakdown.titleKey) {
        "dynasty_title_legend" -> R.string.dynasty_title_legend
        "dynasty_title_powerhouse" -> R.string.dynasty_title_powerhouse
        "dynasty_title_rising" -> R.string.dynasty_title_rising
        "dynasty_title_rooted" -> R.string.dynasty_title_rooted
        else -> R.string.dynasty_title_seedling
    }
    LedgeCard(
        modifier = Modifier.fillMaxWidth(),
        variant = LedgeCardVariant.RAISED,
        tone = Tone.BRAND
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.section_dynasty_score),
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.brand.accent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.inkPrimary
                )
            }
            Text(
                text = stringResource(R.string.format_dynasty_score, breakdown.total),
                style = MaterialTheme.typography.titleMedium,
                fontFamily = LocalMaishaFontFamily.current,
                fontWeight = FontWeight.Bold,
                color = tokens.warm.accent
            )
        }
    }
}

@Composable
private fun FamilyRecordsPanel(
    records: FamilyRecordsSummary,
    countryCode: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = stringResource(R.string.ancestry_hall_records_title),
            icon = AppIcons.Achievements,
            tone = Tone.WARM
        )
        records.richestAncestor?.let { leader ->
            RecordLeaderCard(
                label = stringResource(R.string.ancestry_record_richest),
                leader = leader,
                valueFormatted = formatMoney(leader.metricValue, countryCode),
                icon = AppIcons.Wealth,
                tone = Tone.POSITIVE
            )
        }
        records.longestLived?.let { leader ->
            RecordLeaderCard(
                label = stringResource(R.string.ancestry_record_longest_lived),
                leader = leader,
                valueFormatted = stringResource(R.string.ancestry_record_age_fmt, leader.metricValue),
                icon = AppIcons.Longevity,
                tone = Tone.INFO
            )
        }
        records.mostChildren?.let { leader ->
            RecordLeaderCard(
                label = stringResource(R.string.ancestry_record_most_children),
                leader = leader,
                valueFormatted = stringResource(R.string.ancestry_record_children_fmt, leader.metricValue),
                icon = AppIcons.Family,
                tone = Tone.WARM
            )
        }
    }
}

@Composable
private fun RecordLeaderCard(
    label: String,
    leader: DynastyRecordLeader,
    valueFormatted: String,
    icon: ImageVector,
    tone: Tone
) {
    val tokens = MaishaKitTheme.tokens
    val toneColors = tokens.resolve(tone)
    LedgeCard(
        modifier = Modifier.fillMaxWidth(),
        variant = LedgeCardVariant.FLAT,
        tone = tone
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = toneColors.accent,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = toneColors.accent,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CountryFlag(countryCode = leader.countryCode, size = 14.dp)
                    Text(
                        text = leader.name,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = valueFormatted,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                Text(
                    text = stringResource(R.string.format_generation_short, leader.generation),
                    style = MaterialTheme.typography.labelSmall,
                    color = toneColors.accent
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FamilyVaultPanel(
    vaultAssets: List<com.maisha.game.data.model.Asset>,
    countryCode: String
) {
    val tokens = MaishaKitTheme.tokens
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val heirloomsCount = vaultAssets.count { it.isHeirloom }
        val estatesCount = vaultAssets.count { it.isFamilyEstate && !it.isHeirloom }
        SectionHeader(
            title = stringResource(R.string.ancestry_hall_vault_title),
            subtitle = stringResource(
                R.string.ancestry_hall_vault_counts_fmt,
                pluralStringResource(R.plurals.ancestry_vault_heirlooms_count, heirloomsCount, heirloomsCount),
                pluralStringResource(R.plurals.ancestry_vault_estates_count, estatesCount, estatesCount)
            ),
            icon = AppIcons.HeirloomGem,
            tone = Tone.WARM
        )
        if (vaultAssets.isEmpty()) {
            LedgeCard(
                modifier = Modifier.fillMaxWidth(),
                variant = LedgeCardVariant.SUNKEN,
                tone = Tone.NEUTRAL
            ) {
                Text(
                    text = stringResource(R.string.ancestry_hall_vault_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
            }
        } else {
            vaultAssets.forEach { asset ->
                val spec = if (asset.isHeirloom) HeirloomLoreCatalog.specForAsset(asset) else null
                LedgeCard(
                    modifier = Modifier.fillMaxWidth(),
                    variant = LedgeCardVariant.RAISED,
                    tone = Tone.WARM
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = asset.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.inkPrimary,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatMoney(asset.currentValue, countryCode),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = tokens.warm.accent
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPill(
                                label = stringResource(
                                    if (asset.isHeirloom) R.string.asset_short_heirloom else R.string.estate_badge_preserved
                                ),
                                tone = Tone.WARM
                            )
                            StatusPill(
                                label = stringResource(R.string.format_generation_short, asset.generationAcquired),
                                tone = Tone.INFO
                            )
                            spec?.let { s ->
                                StatusPill(
                                    label = stringResource(heirloomBuffRes(s.buffKey)),
                                    tone = Tone.POSITIVE
                                )
                            }
                        }
                        if (asset.provenance.isNotEmpty()) {
                            val first = asset.provenance.first()
                            val last = asset.provenance.last()
                            Text(
                                text = stringResource(
                                    R.string.estate_provenance_row_fmt,
                                    first.generation,
                                    last.ownerName,
                                    last.year,
                                    last.note.ifBlank { asset.familyHistoryNote }
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.inkSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact horizontal dynasty strip for the life-summary legacy hook.
 * Draws a dashed gold line behind generation nodes.
 */
@Composable
fun AncestryTimelinePreview(
    character: Character,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val ancestors = character.ancestryHistory.sortedBy { it.generationNumber }
    val nodes = ancestors.map { entry ->
        TimelineNode(
            generation = entry.generationNumber,
            name = entry.characterName,
            countryCode = entry.countryCode,
            isCurrent = false
        )
    } + TimelineNode(
        generation = character.generationNumber,
        name = character.name,
        countryCode = character.countryCode,
        isCurrent = true
    )

    if (nodes.isEmpty()) return

    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = LedgeCardVariant.RAISED,
        tone = Tone.WARM
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.section_ancestry_preview),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = tokens.positive.accent
            )
            val lineColor = tokens.warm.accent.copy(alpha = 0.55f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                Box(modifier = Modifier.width((nodes.size * 88).dp)) {
                    Canvas(
                        modifier = Modifier
                            .matchParentSize()
                            .padding(top = 24.dp)
                            .height(44.dp)
                    ) {
                        val y = 22.dp.toPx()
                        drawLine(
                            color = lineColor,
                            start = Offset(28.dp.toPx(), y),
                            end = Offset(size.width - 28.dp.toPx(), y),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(10.dp.toPx(), 8.dp.toPx())
                            )
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        nodes.forEach { node ->
                            AncestryPreviewNode(node = node)
                        }
                    }
                }
            }
        }
    }
}

private data class TimelineNode(
    val generation: Int,
    val name: String,
    val countryCode: String,
    val isCurrent: Boolean
)

@Composable
private fun AncestryPreviewNode(node: TimelineNode) {
    val tokens = MaishaKitTheme.tokens
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(76.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .padding(2.dp),
            contentAlignment = Alignment.Center
        ) {
            PersonAvatar(
                name = node.name,
                size = 40
            )
        }
        Text(
            text = stringResource(R.string.format_generation_short, node.generation),
            style = MaterialTheme.typography.labelSmall,
            color = if (node.isCurrent) tokens.positive.accent else tokens.inkSecondary,
            fontWeight = if (node.isCurrent) FontWeight.Bold else FontWeight.Medium
        )
        Text(
            text = node.name.substringBefore(" "),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            color = if (node.isCurrent) tokens.warm.accent else tokens.inkPrimary
        )
        CountryFlag(countryCode = node.countryCode, size = 14.dp)
    }
}

@Composable
private fun TimelineConnector() {
    val tokens = MaishaKitTheme.tokens
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = tokens.inkTertiary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AncestorTimelineCard(
    entry: AncestryEntry,
    countryCode: String
) {
    val tokens = MaishaKitTheme.tokens
    LedgeCard(
        modifier = Modifier.fillMaxWidth(),
        variant = LedgeCardVariant.RAISED,
        tone = Tone.NEUTRAL
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    label = stringResource(R.string.format_generation_label, entry.generationNumber),
                    tone = Tone.BRAND
                )
                if (entry.birthYear > 0 && entry.deathYear > 0) {
                    Text(
                        text = stringResource(R.string.ancestry_hall_era_fmt, entry.birthYear, entry.deathYear),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkTertiary
                    )
                }
            }
            Text(
                text = entry.characterName,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = LocalMaishaFontFamily.current,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            RelocationFlagChain(
                originCountryCode = entry.countryCode,
                relocatedTo = entry.relocatedTo
            )
            entry.headlineOccupation?.takeIf { it.isNotBlank() }?.let { role ->
                Text(
                    text = role,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.positive.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val age = entry.ageAtDeath
            val cause = entry.cause
            if (age != null && cause != null) {
                Text(
                    text = stringResource(R.string.format_ancestry_death_summary, age, cause),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
            }
            if (age != null && (entry.peakNetWorth > 0 || entry.childrenCount > 0)) {
                Text(
                    text = stringResource(
                        R.string.ancestry_hall_gen_stats_fmt,
                        age,
                        entry.childrenCount,
                        formatMoney(maxOf(entry.peakNetWorth, entry.finalNetWorth), countryCode)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.warm.accent,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (entry.dominantTraits.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    entry.dominantTraits.forEach { traitId ->
                        TagChip(
                            label = TraitUiHelper.traitDisplayName(traitId),
                            tone = TraitUiHelper.traitTone(traitId)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrentCharacterTimelineCard(character: Character) {
    val tokens = MaishaKitTheme.tokens
    LedgeCard(
        modifier = Modifier.fillMaxWidth(),
        variant = LedgeCardVariant.TINTED,
        tone = Tone.POSITIVE
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusPill(
                label = stringResource(R.string.ancestry_you_are_here),
                tone = Tone.POSITIVE
            )
            Text(
                text = stringResource(R.string.format_generation_label, character.generationNumber),
                style = MaterialTheme.typography.labelMedium,
                color = tokens.inkSecondary
            )
            Text(
                text = character.name,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = LocalMaishaFontFamily.current,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            RelocationFlagChain(
                originCountryCode = character.birthCountryCode,
                relocatedTo = character.relocationHistory
            )
            Text(
                text = stringResource(
                    R.string.format_ancestry_living_summary,
                    character.age,
                    CountryCatalog.getCountry(character.countryCode).displayName
                ),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.warm.accent,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun RelocationFlagChain(
    originCountryCode: String,
    relocatedTo: List<String>
) {
    val tokens = MaishaKitTheme.tokens
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CountryFlag(countryCode = originCountryCode, size = 18.dp)
        if (relocatedTo.isNotEmpty()) {
            relocatedTo.forEach { code ->
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = tokens.inkTertiary,
                    modifier = Modifier.size(14.dp)
                )
                CountryFlag(countryCode = code, size = 18.dp)
            }
        }
    }
}
