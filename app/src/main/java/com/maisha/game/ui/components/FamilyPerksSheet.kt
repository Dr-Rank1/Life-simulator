package com.maisha.game.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.local.MetaBonusRepository.LegacyPerksSnapshot
import com.maisha.game.data.model.FamilyPerk
import com.maisha.game.domain.FamilyPerkCatalog
import com.maisha.game.ui.kit.BannerSeverity
import com.maisha.game.ui.kit.InlineBanner
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone

@StringRes
fun familyPerkNameRes(key: String): Int = when (key) {
    "perk_old_money_name" -> R.string.perk_old_money_name
    "perk_scholarly_name" -> R.string.perk_scholarly_name
    "perk_vital_name" -> R.string.perk_vital_name
    "perk_charming_name" -> R.string.perk_charming_name
    "perk_estate_stewards_name" -> R.string.perk_estate_stewards_name
    "perk_artisan_patronage_name" -> R.string.perk_artisan_patronage_name
    "perk_civic_name_name" -> R.string.perk_civic_name_name
    else -> R.string.perk_scholarship_name
}

@StringRes
fun familyPerkDescRes(key: String): Int = when (key) {
    "perk_old_money_desc" -> R.string.perk_old_money_desc
    "perk_scholarly_desc" -> R.string.perk_scholarly_desc
    "perk_vital_desc" -> R.string.perk_vital_desc
    "perk_charming_desc" -> R.string.perk_charming_desc
    "perk_estate_stewards_desc" -> R.string.perk_estate_stewards_desc
    "perk_artisan_patronage_desc" -> R.string.perk_artisan_patronage_desc
    "perk_civic_name_desc" -> R.string.perk_civic_name_desc
    else -> R.string.perk_scholarship_desc
}

@StringRes
fun familyPerkSummaryRes(key: String): Int = when (key) {
    "perk_old_money_summary" -> R.string.perk_old_money_summary
    "perk_scholarly_summary" -> R.string.perk_scholarly_summary
    "perk_vital_summary" -> R.string.perk_vital_summary
    "perk_charming_summary" -> R.string.perk_charming_summary
    "perk_estate_stewards_summary" -> R.string.perk_estate_stewards_summary
    "perk_artisan_patronage_summary" -> R.string.perk_artisan_patronage_summary
    "perk_civic_name_summary" -> R.string.perk_civic_name_summary
    else -> R.string.perk_scholarship_summary
}

@StringRes
fun heirloomStoryRes(key: String): Int = when (key) {
    "heirloom_story_pocket_watch" -> R.string.heirloom_story_pocket_watch
    "heirloom_story_rare_gemstone" -> R.string.heirloom_story_rare_gemstone
    "heirloom_story_ancient_manuscript" -> R.string.heirloom_story_ancient_manuscript
    "heirloom_story_ivory_comb" -> R.string.heirloom_story_ivory_comb
    "heirloom_story_gold_signet" -> R.string.heirloom_story_gold_signet
    "heirloom_story_bronze_compass" -> R.string.heirloom_story_bronze_compass
    "heirloom_story_master_violin" -> R.string.heirloom_story_master_violin
    "heirloom_story_calligraphy_set" -> R.string.heirloom_story_calligraphy_set
    "heirloom_story_spiced_tea_chest" -> R.string.heirloom_story_spiced_tea_chest
    "heirloom_story_mariner_spyglass" -> R.string.heirloom_story_mariner_spyglass
    "heirloom_story_astronomer_astrolabe" -> R.string.heirloom_story_astronomer_astrolabe
    "heirloom_story_weaver_tapestry" -> R.string.heirloom_story_weaver_tapestry
    "heirloom_story_ceramic_vessel" -> R.string.heirloom_story_ceramic_vessel
    "heirloom_story_foundry_typebox" -> R.string.heirloom_story_foundry_typebox
    "heirloom_story_silver_locket" -> R.string.heirloom_story_silver_locket
    else -> R.string.heirloom_story_obsidian_chess
}

@StringRes
fun heirloomBuffRes(key: String): Int = when (key) {
    "heirloom_buff_pocket_watch" -> R.string.heirloom_buff_pocket_watch
    "heirloom_buff_rare_gemstone" -> R.string.heirloom_buff_rare_gemstone
    "heirloom_buff_ancient_manuscript" -> R.string.heirloom_buff_ancient_manuscript
    "heirloom_buff_ivory_comb" -> R.string.heirloom_buff_ivory_comb
    "heirloom_buff_gold_signet" -> R.string.heirloom_buff_gold_signet
    "heirloom_buff_bronze_compass" -> R.string.heirloom_buff_bronze_compass
    "heirloom_buff_master_violin" -> R.string.heirloom_buff_master_violin
    "heirloom_buff_calligraphy_set" -> R.string.heirloom_buff_calligraphy_set
    "heirloom_buff_spiced_tea_chest" -> R.string.heirloom_buff_spiced_tea_chest
    "heirloom_buff_mariner_spyglass" -> R.string.heirloom_buff_mariner_spyglass
    "heirloom_buff_astronomer_astrolabe" -> R.string.heirloom_buff_astronomer_astrolabe
    "heirloom_buff_weaver_tapestry" -> R.string.heirloom_buff_weaver_tapestry
    "heirloom_buff_ceramic_vessel" -> R.string.heirloom_buff_ceramic_vessel
    "heirloom_buff_foundry_typebox" -> R.string.heirloom_buff_foundry_typebox
    "heirloom_buff_silver_locket" -> R.string.heirloom_buff_silver_locket
    else -> R.string.heirloom_buff_obsidian_chess
}

private fun familyPerkIcon(perk: FamilyPerk): ImageVector = when (perk.id) {
    FamilyPerkCatalog.ID_OLD_MONEY -> AppIcons.Wealth
    FamilyPerkCatalog.ID_SCHOLARLY_LINEAGE, FamilyPerkCatalog.ID_MODEST_SCHOLARSHIP -> AppIcons.Education
    FamilyPerkCatalog.ID_VITAL_CONSTITUTION -> AppIcons.Health
    FamilyPerkCatalog.ID_CHARMING_HOUSE -> AppIcons.Family
    FamilyPerkCatalog.ID_ESTATE_STEWARDS -> AppIcons.RealEstate
    FamilyPerkCatalog.ID_ARTISAN_PATRONAGE -> AppIcons.HeirloomGem
    FamilyPerkCatalog.ID_CIVIC_NAME -> AppIcons.Career
    else -> AppIcons.HeirCrown
}

/**
 * Standard [SheetScaffold] body for browsing, unlocking, and equipping up to 3 persistent Family Perks.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyPerksSheet(
    snapshot: LegacyPerksSnapshot,
    onUnlockPerk: (String) -> Unit,
    onToggleActivePerk: (String) -> Unit,
    onDismiss: () -> Unit
) {
    SheetScaffold(
        title = stringResource(R.string.family_perks_title),
        subtitle = stringResource(R.string.family_perks_subtitle),
        leadingIcon = AppIcons.HeirCrown,
        tone = Tone.WARM,
        context = com.maisha.game.ui.theme.MaishaContext.FAMILY,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        onDismiss = onDismiss
    ) {
        FamilyPerksSheetBody(
            snapshot = snapshot,
            onUnlockPerk = onUnlockPerk,
            onToggleActivePerk = onToggleActivePerk
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FamilyPerksSheetBody(
    snapshot: LegacyPerksSnapshot,
    onUnlockPerk: (String) -> Unit,
    onToggleActivePerk: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val activeCapReached = snapshot.activePerkIds.size >= FamilyPerkCatalog.MAX_ACTIVE_PERKS

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StatusPill(
                label = stringResource(R.string.family_perks_lp_fmt, snapshot.legacyPoints),
                tone = Tone.WARM,
                leadingIcon = AppIcons.Achievements
            )
            StatusPill(
                label = stringResource(R.string.family_perks_active_cap_fmt, snapshot.activePerkIds.size),
                tone = if (activeCapReached) Tone.INFO else Tone.POSITIVE,
                leadingIcon = AppIcons.HeirCrown
            )
        }

        if (activeCapReached) {
            InlineBanner(
                message = stringResource(R.string.family_perks_max_reached),
                severity = BannerSeverity.INFO
            )
        }

        FamilyPerkCatalog.ALL.forEach { perk ->
            val unlocked = perk.id in snapshot.unlockedPerkIds
            val active = perk.id in snapshot.activePerkIds
            val canAfford = snapshot.legacyPoints >= perk.costPoints
            LedgeCard(
                modifier = Modifier.fillMaxWidth(),
                variant = if (active) LedgeCardVariant.TINTED else LedgeCardVariant.RAISED,
                tone = if (active) Tone.WARM else Tone.NEUTRAL
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(familyPerkNameRes(perk.nameKey)),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.inkPrimary
                            )
                            Text(
                                text = stringResource(familyPerkSummaryRes(perk.summaryKey)),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) tokens.warm.accent else tokens.positive.accent
                            )
                        }
                        StatusPill(
                            label = if (active) {
                                stringResource(R.string.family_perks_equipped)
                            } else if (unlocked) {
                                stringResource(R.string.family_perks_unlocked_badge)
                            } else {
                                stringResource(R.string.family_perks_lp_fmt, perk.costPoints)
                            },
                            tone = when {
                                active -> Tone.WARM
                                unlocked -> Tone.POSITIVE
                                else -> Tone.NEUTRAL
                            },
                            leadingIcon = familyPerkIcon(perk)
                        )
                    }

                    Text(
                        text = stringResource(familyPerkDescRes(perk.descKey)),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )

                    if (!unlocked) {
                        LedgeButton(
                            text = stringResource(R.string.family_perks_unlock_fmt, perk.costPoints),
                            onClick = { onUnlockPerk(perk.id) },
                            variant = LedgeButtonVariant.PRIMARY,
                            size = LedgeButtonSize.SMALL,
                            tone = Tone.WARM,
                            leadingIcon = AppIcons.Achievements,
                            enabled = canAfford,
                            fillMaxWidth = true
                        )
                    } else {
                        LedgeButton(
                            text = stringResource(
                                if (active) R.string.family_perks_unequip else R.string.family_perks_equip
                            ),
                            onClick = { onToggleActivePerk(perk.id) },
                            variant = if (active) LedgeButtonVariant.SECONDARY else LedgeButtonVariant.PRIMARY,
                            size = LedgeButtonSize.SMALL,
                            tone = if (active) Tone.NEUTRAL else Tone.POSITIVE,
                            leadingIcon = AppIcons.HeirCrown,
                            enabled = active || !activeCapReached,
                            fillMaxWidth = true
                        )
                    }
                }
            }
        }
    }
}
