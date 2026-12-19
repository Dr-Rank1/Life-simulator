package com.maisha.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CrimeTarget
import com.maisha.game.data.model.CrimeType
import com.maisha.game.domain.CrimeEngine
import com.maisha.game.ui.kit.AgeLockChip
import com.maisha.game.ui.kit.BannerSeverity
import com.maisha.game.ui.kit.InlineBanner
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.PriceChip
import com.maisha.game.ui.kit.RiskChip
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.StatBar
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.theme.ActionCategoryIcon
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney

private enum class CrimeHeistTier {
    STREET_HUSTLES,
    BURGLARY_GTA,
    ARMED_HEISTS
}

/**
 * Standard [SheetScaffold] wrapper for [CrimeHeistBoard]. Uses a single scrollable [Column].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrimeHeistBoardSheet(
    character: Character,
    crimeEngine: CrimeEngine,
    onAttemptStreetCrime: (CrimeType) -> Unit,
    onAttemptTargetedCrime: (CrimeTarget) -> Unit,
    onCaseTarget: (CrimeTarget) -> Unit,
    onLayLow: () -> Unit,
    onBribeInformant: () -> Unit,
    onRequestExpungement: () -> Unit,
    onDismiss: () -> Unit
) {
    val heat = character.criminalRecord.heatLevel
    SheetScaffold(
        title = stringResource(R.string.act_cat_crime_title),
        subtitle = if (character.criminalRecord.hasRecord || heat > 0) {
            stringResource(R.string.action_subtitle_heat_fmt, heat)
        } else {
            stringResource(R.string.act_cat_crime_desc)
        },
        leadingIcon = AppIcons.forActionCategory(ActionCategoryIcon.CRIME),
        tone = Tone.DANGER,
        context = com.maisha.game.ui.theme.MaishaContext.CRIME,
        onDismiss = onDismiss
    ) {
        CrimeHeistBoard(
            character = character,
            crimeEngine = crimeEngine,
            onAttemptStreetCrime = onAttemptStreetCrime,
            onAttemptTargetedCrime = onAttemptTargetedCrime,
            onCaseTarget = onCaseTarget,
            onLayLow = onLayLow,
            onBribeInformant = onBribeInformant,
            onRequestExpungement = onRequestExpungement
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrimeHeistBoard(
    character: Character,
    crimeEngine: CrimeEngine,
    onAttemptStreetCrime: (CrimeType) -> Unit,
    onAttemptTargetedCrime: (CrimeTarget) -> Unit,
    onCaseTarget: (CrimeTarget) -> Unit,
    onLayLow: () -> Unit,
    onBribeInformant: () -> Unit,
    onRequestExpungement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val dangerColors = tokens.resolve(Tone.DANGER)
    val record = character.criminalRecord
    var selectedTier by remember { mutableIntStateOf(0) }
    val currentTier = CrimeHeistTier.entries[selectedTier]
    val bribeCost = EconomyScaler.scaleAmount(12_000, character.countryCode)
    val canBribe = character.stats.money >= bribeCost && !record.heatActionDoneThisYear

    val wantedLevel = when {
        record.heatLevel >= 90 -> 5
        record.heatLevel >= 70 -> 4
        record.heatLevel >= 45 -> 3
        record.heatLevel >= 20 -> 2
        else -> 1
    }

    val heatStatusText = when (wantedLevel) {
        5 -> stringResource(R.string.heat_status_most_wanted)
        4 -> stringResource(R.string.heat_status_critical)
        3 -> stringResource(R.string.heat_status_hot)
        2 -> stringResource(R.string.heat_status_monitored)
        else -> stringResource(R.string.heat_status_cold)
    }

    val notorietyRank = when {
        record.notoriety >= 75 -> stringResource(R.string.notoriety_kingpin)
        record.notoriety >= 40 -> stringResource(R.string.notoriety_infamous)
        record.notoriety >= 15 -> stringResource(R.string.notoriety_hustler)
        else -> stringResource(R.string.notoriety_amateur)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        LedgeCard(
            variant = LedgeCardVariant.TINTED,
            tone = Tone.DANGER,
            hasLedge = true,
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(dangerColors.container)
                            .border(BorderStroke(1.dp, dangerColors.border), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.UnderworldHeat,
                            contentDescription = null,
                            tint = dangerColors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.underworld_board_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$notorietyRank (${record.notoriety}%)",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        label = stringResource(R.string.label_wanted_level, wantedLevel),
                        tone = if (wantedLevel >= 4) Tone.DANGER else if (wantedLevel == 3) Tone.WARNING else Tone.BRAND
                    )
                }

                StatBar(
                    label = "${stringResource(R.string.heat_meter_title)} — $heatStatusText",
                    value = record.heatLevel,
                    icon = AppIcons.UnderworldHeat,
                    invertPolarity = true
                )

                if (record.heatLevel >= 45) {
                    val penaltyPct = (record.heatLevel * 0.25f).toInt()
                    InlineBanner(
                        message = stringResource(R.string.label_heat_penalty_warning, record.heatLevel, penaltyPct),
                        severity = BannerSeverity.WARNING
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LedgeButton(
                        text = stringResource(R.string.btn_lay_low_safehouse),
                        onClick = onLayLow,
                        enabled = !record.heatActionDoneThisYear && record.heatLevel > 0,
                        variant = LedgeButtonVariant.SECONDARY,
                        size = LedgeButtonSize.SMALL,
                        fillMaxWidth = true
                    )
                    LedgeButton(
                        text = stringResource(
                            R.string.btn_bribe_police_informant,
                            formatMoney(bribeCost, character.countryCode)
                        ),
                        onClick = onBribeInformant,
                        enabled = canBribe && record.heatLevel > 0,
                        variant = LedgeButtonVariant.DANGER,
                        size = LedgeButtonSize.SMALL,
                        fillMaxWidth = true
                    )
                }
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CrimeHeistTier.entries.forEachIndexed { index, tier ->
                val label = when (tier) {
                    CrimeHeistTier.STREET_HUSTLES -> stringResource(R.string.tab_street_crimes)
                    CrimeHeistTier.BURGLARY_GTA -> stringResource(R.string.tab_property_gta)
                    CrimeHeistTier.ARMED_HEISTS -> stringResource(R.string.tab_major_heists)
                }
                TagChip(
                    label = label,
                    selected = selectedTier == index,
                    tone = Tone.DANGER,
                    onClick = { selectedTier = index }
                )
            }
        }

        when (currentTier) {
            CrimeHeistTier.STREET_HUSTLES -> {
                StreetHustleCard(
                    title = stringResource(R.string.crime_pickpocket_title),
                    description = stringResource(
                        R.string.crime_pickpocket_desc,
                        CountryCatalog.flavorFor(character.countryCode).commonTransportMode
                    ),
                    estPayout = formatMoney(EconomyScaler.scaleAmount(450, character.countryCode), character.countryCode),
                    payoutTier = stringResource(R.string.payout_tier_low),
                    heatGain = 8,
                    oddsPercent = (crimeEngine.successChance(character, CrimeType.PICKPOCKET) * 100).toInt(),
                    icon = AppIcons.CrimePickpocket,
                    riskLevel = ActivityRiskLevel.MODERATE,
                    onExecute = { onAttemptStreetCrime(CrimeType.PICKPOCKET) }
                )

                StreetHustleCard(
                    title = stringResource(R.string.crime_shoplift_title),
                    description = stringResource(R.string.crime_shoplift_desc),
                    estPayout = formatMoney(EconomyScaler.scaleAmount(1_200, character.countryCode), character.countryCode),
                    payoutTier = stringResource(R.string.payout_tier_low),
                    heatGain = 12,
                    oddsPercent = (crimeEngine.successChance(character, CrimeType.SHOPLIFT) * 100).toInt(),
                    icon = AppIcons.CrimeShoplift,
                    riskLevel = ActivityRiskLevel.MODERATE,
                    onExecute = { onAttemptStreetCrime(CrimeType.SHOPLIFT) }
                )

                StreetHustleCard(
                    title = stringResource(R.string.crime_fraud_title),
                    description = stringResource(R.string.crime_fraud_desc),
                    estPayout = formatMoney(EconomyScaler.scaleAmount(6_500, character.countryCode), character.countryCode),
                    payoutTier = stringResource(R.string.payout_tier_med),
                    heatGain = 18,
                    oddsPercent = (crimeEngine.successChance(character, CrimeType.FRAUD) * 100).toInt(),
                    icon = AppIcons.CrimeFraud,
                    riskLevel = ActivityRiskLevel.HIGH,
                    onExecute = { onAttemptStreetCrime(CrimeType.FRAUD) }
                )
            }

            CrimeHeistTier.BURGLARY_GTA -> {
                listOf(
                    CrimeTarget.BURGLARY_APARTMENT,
                    CrimeTarget.BURGLARY_SUBURB,
                    CrimeTarget.BURGLARY_MANSION,
                    CrimeTarget.GTA_SEDAN,
                    CrimeTarget.GTA_LUXURY_SUV,
                    CrimeTarget.GTA_SUPERCAR
                ).forEach { target ->
                    TargetedHeistCard(
                        target = target,
                        character = character,
                        crimeEngine = crimeEngine,
                        onExecute = { onAttemptTargetedCrime(target) },
                        onCase = { onCaseTarget(target) }
                    )
                }
            }

            CrimeHeistTier.ARMED_HEISTS -> {
                listOf(
                    CrimeTarget.HEIST_CONVENIENCE,
                    CrimeTarget.HEIST_JEWELRY,
                    CrimeTarget.HEIST_BANK_VAULT
                ).forEach { target ->
                    TargetedHeistCard(
                        target = target,
                        character = character,
                        crimeEngine = crimeEngine,
                        onExecute = { onAttemptTargetedCrime(target) },
                        onCase = { onCaseTarget(target) }
                    )
                }
            }
        }

        if (record.hasRecord && !record.recordExpunged) {
            val expungeFee = crimeEngine.expungementFee(character)
            val canAffordExpunge = character.stats.money >= expungeFee
            LedgeCard(
                variant = LedgeCardVariant.TINTED,
                tone = Tone.WARM,
                hasLedge = true,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.btn_request_expungement),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        PriceChip(
                            formattedPrice = formatMoney(expungeFee, character.countryCode),
                            affordable = canAffordExpunge
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.dialog_expunge_body,
                            formatMoney(expungeFee, character.countryCode)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                    LedgeButton(
                        text = stringResource(R.string.btn_request_expungement),
                        onClick = onRequestExpungement,
                        variant = LedgeButtonVariant.SECONDARY,
                        tone = Tone.WARM,
                        size = LedgeButtonSize.SMALL,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StreetHustleCard(
    title: String,
    description: String,
    estPayout: String,
    payoutTier: String,
    heatGain: Int,
    oddsPercent: Int,
    icon: ImageVector,
    riskLevel: ActivityRiskLevel,
    onExecute: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val dangerColors = tokens.resolve(Tone.DANGER)
    val oddsTier = ActionOddsTier.fromSuccessPercent(oddsPercent)

    LedgeCard(
        variant = LedgeCardVariant.RAISED,
        tone = Tone.NEUTRAL,
        hasLedge = true,
        contentPadding = PaddingValues(14.dp),
        onClick = onExecute
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(dangerColors.container)
                        .border(BorderStroke(1.dp, dangerColors.border), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = dangerColors.accent, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(label = payoutTier, tone = Tone.POSITIVE)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    label = stringResource(R.string.label_payout_range, estPayout),
                    tone = Tone.POSITIVE
                )
                StatusPill(
                    label = stringResource(R.string.label_heat_risk, heatGain),
                    tone = Tone.DANGER
                )
                StatusPill(
                    label = stringResource(oddsTier.labelRes),
                    tone = oddsTier.tone
                )
                RiskChip(riskLevel = riskLevel)
            }

            LedgeButton(
                text = stringResource(R.string.btn_execute_crime),
                onClick = onExecute,
                leadingIcon = AppIcons.HeistMask,
                variant = LedgeButtonVariant.DANGER,
                size = LedgeButtonSize.SMALL,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TargetedHeistCard(
    target: CrimeTarget,
    character: Character,
    crimeEngine: CrimeEngine,
    onExecute: () -> Unit,
    onCase: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val isCased = character.criminalRecord.casedTarget == target
    val scaledPayout = EconomyScaler.scaleAmount(target.baseReward, character.countryCode)
    val odds = (crimeEngine.calculateTargetCrimeSuccessChance(character, target) * 100).toInt()
    val oddsTier = ActionOddsTier.fromSuccessPercent(odds)
    val minAge = if (target.category == "Armed Heist") 18 else 16
    val lockedByAge = character.age < minAge
    val heatCost = if (target.category == "Armed Heist") 30 else 15
    val cardTone = if (isCased) Tone.WARM else Tone.DANGER
    val iconColors = tokens.resolve(cardTone)

    val payoutTierLabel = when (target.category) {
        "Armed Heist" -> if (target == CrimeTarget.HEIST_BANK_VAULT) {
            stringResource(R.string.payout_tier_syndicate)
        } else {
            stringResource(R.string.payout_tier_high)
        }
        else -> stringResource(R.string.payout_tier_med)
    }

    val cleanTargetName = target.name.lowercase().replace('_', ' ').replaceFirstChar { it.titlecase() }

    LedgeCard(
        variant = if (isCased) LedgeCardVariant.TINTED else LedgeCardVariant.RAISED,
        tone = if (lockedByAge) Tone.MUTED else if (isCased) Tone.WARM else Tone.NEUTRAL,
        hasLedge = !lockedByAge,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconColors.container)
                        .border(BorderStroke(1.dp, iconColors.border), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isCased) AppIcons.Smarts else AppIcons.HeistMask,
                        contentDescription = null,
                        tint = iconColors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.action_crime_targeted_title_fmt, target.category, cleanTargetName),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (lockedByAge) tokens.inkTertiary else tokens.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "+${target.notorietyGain}% Notoriety",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                }

                StatusPill(
                    label = if (isCased) stringResource(R.string.label_target_cased_bonus) else payoutTierLabel,
                    tone = if (isCased) Tone.WARM else Tone.POSITIVE
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    label = stringResource(R.string.label_payout_range, formatMoney(scaledPayout, character.countryCode)),
                    tone = Tone.POSITIVE
                )
                StatusPill(
                    label = stringResource(R.string.label_heat_risk, heatCost),
                    tone = Tone.DANGER
                )
                StatusPill(
                    label = stringResource(oddsTier.labelRes),
                    tone = oddsTier.tone
                )
                RiskChip(
                    riskLevel = if (target.category == "Armed Heist") ActivityRiskLevel.UNDERWORLD else ActivityRiskLevel.HIGH
                )
                if (lockedByAge) {
                    AgeLockChip(requiredAge = minAge, unlocked = false)
                }
            }

            if (!lockedByAge) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isCased && character.criminalRecord.heatLevel < 85) {
                        LedgeButton(
                            text = stringResource(R.string.btn_case_blueprint),
                            onClick = onCase,
                            leadingIcon = AppIcons.Smarts,
                            variant = LedgeButtonVariant.SECONDARY,
                            size = LedgeButtonSize.SMALL,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    LedgeButton(
                        text = stringResource(R.string.btn_execute_crime),
                        onClick = onExecute,
                        leadingIcon = AppIcons.HeistMask,
                        variant = LedgeButtonVariant.DANGER,
                        size = LedgeButtonSize.SMALL,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
