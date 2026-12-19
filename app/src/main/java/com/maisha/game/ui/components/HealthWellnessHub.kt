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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.CareTier
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.HealthCondition
import com.maisha.game.data.model.LifestyleOption
import com.maisha.game.domain.HealthEngine
import com.maisha.game.domain.HealthEngine.VitalityTier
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
import com.maisha.game.ui.kit.SectionHeader
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.StatBar
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.theme.ActionCategoryIcon
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney

/**
 * Standard [SheetScaffold] host for [HealthWellnessHub]. Uses a single scrollable [Column] and swaps
 * cleanly to an in-sheet confirmation view instead of stacking dialogs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthWellnessHubSheet(
    character: Character,
    onVisitDoctor: (String, CareTier) -> Unit,
    onSetLifestyleOption: (LifestyleOption, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val untreatedCount = character.activeConditions.count { !it.treated }
    SheetScaffold(
        title = stringResource(R.string.act_cat_doctor_health_title),
        subtitle = if (untreatedCount > 0) {
            pluralStringResource(R.plurals.untreated_conditions_count, untreatedCount, untreatedCount)
        } else {
            stringResource(R.string.act_cat_doctor_health_desc)
        },
        leadingIcon = AppIcons.forActionCategory(ActionCategoryIcon.DOCTOR_HEALTH),
        context = com.maisha.game.ui.theme.MaishaContext.HEALTH,
        tone = if (untreatedCount > 0) Tone.DANGER else Tone.POSITIVE,
        onDismiss = onDismiss
    ) {
        HealthWellnessHub(
            character = character,
            onVisitDoctor = onVisitDoctor,
            onSetLifestyleOption = onSetLifestyleOption,
            onDismiss = onDismiss
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HealthWellnessHub(
    character: Character,
    onVisitDoctor: (String, CareTier) -> Unit,
    onSetLifestyleOption: (LifestyleOption, Boolean) -> Unit,
    @Suppress("UNUSED_PARAMETER") onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val healthEngine = remember { HealthEngine() }
    val untreated = character.activeConditions.filter { !it.treated }
    var selectedTreatment by remember { mutableStateOf<Triple<HealthCondition, CareTier, Int>?>(null) }
    var lifestyleToConfirm by remember { mutableStateOf<Pair<LifestyleOption, Boolean>?>(null) }

    val activeTreatment = selectedTreatment
    val activeLifestyle = lifestyleToConfirm

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        when {
            activeTreatment != null -> {
                val (condition, tier, cost) = activeTreatment
                val canAfford = cost == 0 || character.stats.money >= cost
                val tierTitle = careTierTitle(tier, character.countryCode)
                val odds = healthEngine.calculateRecoveryOdds(character, condition, tier)
                val oddsTier = ActionOddsTier.fromSuccessPercent(odds)

                LedgeCard(
                    variant = LedgeCardVariant.TINTED,
                    tone = oddsTier.tone,
                    hasLedge = true,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(
                            title = stringResource(R.string.dialog_seek_treatment_title),
                            subtitle = stringResource(R.string.health_confirm_treat_subtitle),
                            icon = AppIcons.HealthHospital,
                            tone = oddsTier.tone
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPill(
                                label = stringResource(oddsTier.labelRes),
                                tone = oddsTier.tone
                            )
                            PriceChip(
                                formattedPrice = if (cost > 0) formatMoney(cost, character.countryCode) else stringResource(R.string.health_free),
                                affordable = canAfford
                            )
                        }

                        Text(
                            text = stringResource(
                                R.string.dialog_seek_treatment_desc,
                                condition.name,
                                tierTitle,
                                if (cost > 0) formatMoney(cost, character.countryCode) else stringResource(R.string.health_free),
                                "$odds%"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.inkPrimary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LedgeButton(
                                text = stringResource(R.string.btn_cancel),
                                onClick = { selectedTreatment = null },
                                variant = LedgeButtonVariant.SECONDARY,
                                size = LedgeButtonSize.MEDIUM,
                                modifier = Modifier.weight(1f)
                            )
                            LedgeButton(
                                text = stringResource(R.string.btn_visit_doctor),
                                onClick = {
                                    selectedTreatment = null
                                    onVisitDoctor(condition.id, tier)
                                },
                                enabled = canAfford,
                                variant = LedgeButtonVariant.PRIMARY,
                                tone = if (tier == CareTier.PRIVATE_HOSPITAL) Tone.BRAND else Tone.POSITIVE,
                                size = LedgeButtonSize.MEDIUM,
                                modifier = Modifier.weight(1.2f)
                            )
                        }
                    }
                }
            }

            activeLifestyle != null -> {
                val (option, enable) = activeLifestyle
                val cost = when (option) {
                    LifestyleOption.GYM -> EconomyScaler.scaleAmount(HealthEngine.GYM_YEARLY_COST, character.countryCode)
                    LifestyleOption.DIET -> EconomyScaler.scaleAmount(HealthEngine.DIET_YEARLY_COST, character.countryCode)
                    LifestyleOption.THERAPIST -> EconomyScaler.scaleAmount(HealthEngine.THERAPIST_YEARLY_COST, character.countryCode)
                    LifestyleOption.HEALTH_INSURANCE -> EconomyScaler.scaleAmount(HealthEngine.HEALTH_INSURANCE_YEARLY_COST, character.countryCode)
                }
                val optionName = when (option) {
                    LifestyleOption.GYM -> stringResource(R.string.health_sub_gym_title)
                    LifestyleOption.DIET -> stringResource(R.string.health_sub_diet_title)
                    LifestyleOption.THERAPIST -> stringResource(R.string.health_sub_therapist_title)
                    LifestyleOption.HEALTH_INSURANCE -> stringResource(R.string.health_sub_insurance_title)
                }

                LedgeCard(
                    variant = LedgeCardVariant.TINTED,
                    tone = if (enable) Tone.BRAND else Tone.WARNING,
                    hasLedge = true,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(
                            title = if (enable) stringResource(R.string.dialog_lifestyle_enable_title) else stringResource(R.string.dialog_lifestyle_disable_title),
                            subtitle = stringResource(R.string.health_confirm_sub_subtitle),
                            icon = AppIcons.Health,
                            tone = if (enable) Tone.BRAND else Tone.WARNING
                        )

                        Text(
                            text = if (enable) {
                                stringResource(
                                    R.string.dialog_lifestyle_enable_desc,
                                    optionName,
                                    formatMoney(cost, character.countryCode)
                                )
                            } else {
                                stringResource(R.string.dialog_lifestyle_disable_desc, optionName)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.inkPrimary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LedgeButton(
                                text = stringResource(R.string.btn_cancel),
                                onClick = { lifestyleToConfirm = null },
                                variant = LedgeButtonVariant.SECONDARY,
                                size = LedgeButtonSize.MEDIUM,
                                modifier = Modifier.weight(1f)
                            )
                            LedgeButton(
                                text = if (enable) stringResource(R.string.btn_subscribe) else stringResource(R.string.btn_cancel_subscription),
                                onClick = {
                                    lifestyleToConfirm = null
                                    onSetLifestyleOption(option, enable)
                                },
                                variant = if (enable) LedgeButtonVariant.PRIMARY else LedgeButtonVariant.DANGER,
                                tone = if (enable) Tone.POSITIVE else Tone.DANGER,
                                size = LedgeButtonSize.MEDIUM,
                                modifier = Modifier.weight(1.2f)
                            )
                        }
                    }
                }
            }

            else -> {
                VitalitySummaryCard(
                    character = character,
                    healthEngine = healthEngine
                )

                if (character.age < 3) {
                    InlineBanner(
                        title = stringResource(R.string.label_infant_care_free),
                        message = stringResource(R.string.infancy_care_guarantee),
                        severity = BannerSeverity.SUCCESS
                    )
                }

                if (untreated.isNotEmpty()) {
                    InlineBanner(
                        title = stringResource(R.string.drain_alert_title),
                        message = stringResource(R.string.drain_alert_desc, healthEngine.totalAnnualDrain(character)),
                        severity = BannerSeverity.ERROR
                    )
                }

                SectionHeader(
                    title = stringResource(R.string.label_active_conditions),
                    subtitle = if (untreated.isNotEmpty()) {
                        pluralStringResource(R.plurals.untreated_conditions_count, untreated.size, untreated.size)
                    } else null,
                    icon = AppIcons.HealthHospital,
                    tone = if (untreated.isNotEmpty()) Tone.DANGER else Tone.POSITIVE
                )

                if (untreated.isEmpty()) {
                    CleanBillOfHealthCard()
                } else {
                    untreated.forEach { condition ->
                        key(condition.id) {
                            ConditionTreatmentCard(
                                character = character,
                                condition = condition,
                                healthEngine = healthEngine,
                                onSelectTier = { tier, cost ->
                                    selectedTreatment = Triple(condition, tier, cost)
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(
                    title = stringResource(R.string.label_wellness_subscriptions),
                    icon = AppIcons.Peaceful,
                    tone = Tone.POSITIVE
                )

                WellnessSubscriptionsSection(
                    character = character,
                    onToggleLifestyle = { option, enable ->
                        lifestyleToConfirm = Pair(option, enable)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun careTierTitle(tier: CareTier, countryCode: String): String = when (tier) {
    CareTier.PUBLIC_CLINIC -> stringResource(R.string.care_public_clinic)
    CareTier.PRIVATE_HOSPITAL -> CountryCatalog.flavorFor(countryCode).privateHospitalName
    CareTier.ALTERNATIVE_MEDICINE -> stringResource(R.string.care_alternative_medicine)
    CareTier.MENTAL_WELLNESS -> stringResource(R.string.care_mental_wellness)
}

@Composable
private fun VitalitySummaryCard(
    character: Character,
    healthEngine: HealthEngine
) {
    val tokens = MaishaKitTheme.tokens
    val vitalityTier = healthEngine.getVitalityTier(character.stats.health)
    val (tierLabelRes, tierTone) = when (vitalityTier) {
        VitalityTier.PEAK -> Pair(R.string.vitality_status_peak, Tone.POSITIVE)
        VitalityTier.STABLE -> Pair(R.string.vitality_status_stable, Tone.BRAND)
        VitalityTier.COMPROMISED -> Pair(R.string.vitality_status_compromised, Tone.WARNING)
        VitalityTier.CRITICAL -> Pair(R.string.vitality_status_critical, Tone.DANGER)
    }
    val tierColors = tokens.resolve(tierTone)

    LedgeCard(
        variant = LedgeCardVariant.TINTED,
        tone = tierTone,
        hasLedge = true,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(tierColors.container)
                            .border(BorderStroke(1.dp, tierColors.border), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Health,
                            contentDescription = null,
                            tint = tierColors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.label_vitality),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary
                        )
                        StatusPill(
                            label = stringResource(tierLabelRes),
                            tone = tierTone
                        )
                    }
                }

                StatusPill(
                    label = if (character.lifestyle.hasHealthInsurance) {
                        stringResource(R.string.health_sub_active)
                    } else {
                        stringResource(R.string.health_sub_insurance_title).substringBefore(' ')
                    },
                    tone = if (character.lifestyle.hasHealthInsurance) Tone.POSITIVE else Tone.MUTED
                )
            }

            StatBar(
                label = stringResource(R.string.life_stat_short_health),
                value = character.stats.health,
                icon = AppIcons.Health
            )

            StatBar(
                label = stringResource(R.string.life_stat_short_happy),
                value = character.stats.happiness,
                icon = AppIcons.Happiness
            )
        }
    }
}

@Composable
private fun CleanBillOfHealthCard() {
    val tokens = MaishaKitTheme.tokens
    val positive = tokens.resolve(Tone.POSITIVE)
    LedgeCard(
        variant = LedgeCardVariant.TINTED,
        tone = Tone.POSITIVE,
        hasLedge = false,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(positive.container)
                    .border(BorderStroke(1.dp, positive.border), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Peaceful,
                    contentDescription = null,
                    tint = positive.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = stringResource(R.string.label_no_conditions),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = tokens.inkPrimary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConditionTreatmentCard(
    character: Character,
    condition: HealthCondition,
    healthEngine: HealthEngine,
    onSelectTier: (CareTier, Int) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val severityTone = when (condition.severity) {
        1 -> Tone.POSITIVE
        2 -> Tone.WARNING
        else -> Tone.DANGER
    }

    LedgeCard(
        variant = LedgeCardVariant.RAISED,
        tone = severityTone,
        hasLedge = true,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = condition.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                if (condition.yearsUntreated > 0) {
                    Text(
                        text = if (condition.yearsUntreated == 1) {
                            stringResource(R.string.label_years_untreated, condition.yearsUntreated)
                        } else {
                            stringResource(R.string.label_years_untreated_plural, condition.yearsUntreated)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.danger.accent
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val (severityLabelRes, drainLabelRes) = when (condition.severity) {
                        1 -> Pair(R.string.label_severity_mild, R.string.label_drain_mild)
                        2 -> Pair(R.string.label_severity_moderate, R.string.label_drain_moderate)
                        else -> Pair(R.string.label_severity_severe, R.string.label_drain_severe)
                    }
                    StatusPill(
                        label = "${stringResource(severityLabelRes)} (${stringResource(drainLabelRes)})",
                        tone = severityTone
                    )
                    if (condition.isChronic) {
                        StatusPill(
                            label = stringResource(R.string.health_condition_chronic),
                            tone = Tone.INFO
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val privateHospitalName = CountryCatalog.flavorFor(character.countryCode).privateHospitalName
                val privateOdds = healthEngine.calculateRecoveryOdds(character, condition, CareTier.PRIVATE_HOSPITAL)

                CareTierRow(
                    character = character,
                    condition = condition,
                    tier = CareTier.PUBLIC_CLINIC,
                    healthEngine = healthEngine,
                    icon = AppIcons.HealthClinic,
                    name = stringResource(R.string.care_public_clinic),
                    description = stringResource(R.string.treatment_tradeoff_public),
                    onSelect = onSelectTier
                )

                CareTierRow(
                    character = character,
                    condition = condition,
                    tier = CareTier.PRIVATE_HOSPITAL,
                    healthEngine = healthEngine,
                    icon = AppIcons.HealthHospital,
                    name = privateHospitalName,
                    description = stringResource(R.string.treatment_tradeoff_private, privateOdds),
                    onSelect = onSelectTier
                )

                CareTierRow(
                    character = character,
                    condition = condition,
                    tier = CareTier.ALTERNATIVE_MEDICINE,
                    healthEngine = healthEngine,
                    icon = AppIcons.Peaceful,
                    name = stringResource(R.string.care_alternative_medicine),
                    description = stringResource(R.string.treatment_tradeoff_alternative),
                    onSelect = onSelectTier
                )

                CareTierRow(
                    character = character,
                    condition = condition,
                    tier = CareTier.MENTAL_WELLNESS,
                    healthEngine = healthEngine,
                    icon = AppIcons.Happiness,
                    name = stringResource(R.string.care_mental_wellness),
                    description = stringResource(R.string.treatment_tradeoff_therapy),
                    onSelect = onSelectTier
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CareTierRow(
    character: Character,
    condition: HealthCondition,
    tier: CareTier,
    healthEngine: HealthEngine,
    icon: ImageVector,
    name: String,
    description: String,
    onSelect: (CareTier, Int) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val cost = healthEngine.estimateTreatmentCost(character, condition.severity, tier)
    val canAfford = cost == 0 || character.stats.money >= cost
    val odds = healthEngine.calculateRecoveryOdds(character, condition, tier)
    val oddsTier = ActionOddsTier.fromSuccessPercent(odds)
    val rowTone = if (canAfford) Tone.BRAND else Tone.MUTED
    val iconColors = tokens.resolve(rowTone)

    LedgeCard(
        variant = LedgeCardVariant.SUNKEN,
        tone = Tone.NEUTRAL,
        hasLedge = false,
        contentPadding = PaddingValues(12.dp),
        onClick = { if (canAfford) onSelect(tier, cost) },
        enabled = canAfford
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(iconColors.container)
                        .border(BorderStroke(1.dp, iconColors.border), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (canAfford) tokens.inkPrimary else tokens.inkTertiary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    PriceChip(
                        formattedPrice = if (cost > 0) formatMoney(cost, character.countryCode) else stringResource(R.string.health_free),
                        affordable = canAfford
                    )
                    StatusPill(
                        label = stringResource(R.string.health_odds_fmt, odds),
                        tone = oddsTier.tone
                    )
                }

                LedgeButton(
                    text = stringResource(R.string.health_treat_btn),
                    onClick = { onSelect(tier, cost) },
                    enabled = canAfford,
                    variant = LedgeButtonVariant.PRIMARY,
                    size = LedgeButtonSize.SMALL
                )
            }
        }
    }
}

@Composable
private fun WellnessSubscriptionsSection(
    character: Character,
    onToggleLifestyle: (LifestyleOption, Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SubscriptionRow(
            title = stringResource(R.string.health_sub_gym_title),
            description = stringResource(R.string.lifestyle_gym_desc),
            cost = EconomyScaler.scaleAmount(HealthEngine.GYM_YEARLY_COST, character.countryCode),
            active = character.lifestyle.hasGymMembership,
            countryCode = character.countryCode,
            onToggle = { onToggleLifestyle(LifestyleOption.GYM, !character.lifestyle.hasGymMembership) }
        )

        SubscriptionRow(
            title = stringResource(R.string.health_sub_diet_title),
            description = stringResource(R.string.lifestyle_diet_desc),
            cost = EconomyScaler.scaleAmount(HealthEngine.DIET_YEARLY_COST, character.countryCode),
            active = character.lifestyle.isVegan,
            countryCode = character.countryCode,
            onToggle = { onToggleLifestyle(LifestyleOption.DIET, !character.lifestyle.isVegan) }
        )

        SubscriptionRow(
            title = stringResource(R.string.health_sub_therapist_title),
            description = stringResource(R.string.lifestyle_therapist_desc),
            cost = EconomyScaler.scaleAmount(HealthEngine.THERAPIST_YEARLY_COST, character.countryCode),
            active = character.lifestyle.hasTherapist,
            countryCode = character.countryCode,
            onToggle = { onToggleLifestyle(LifestyleOption.THERAPIST, !character.lifestyle.hasTherapist) }
        )

        SubscriptionRow(
            title = stringResource(R.string.health_sub_insurance_title),
            description = stringResource(R.string.lifestyle_insurance_desc),
            cost = EconomyScaler.scaleAmount(HealthEngine.HEALTH_INSURANCE_YEARLY_COST, character.countryCode),
            active = character.lifestyle.hasHealthInsurance,
            countryCode = character.countryCode,
            ageLocked = character.age < 18,
            onToggle = { onToggleLifestyle(LifestyleOption.HEALTH_INSURANCE, !character.lifestyle.hasHealthInsurance) }
        )
    }
}

@Composable
private fun SubscriptionRow(
    title: String,
    description: String,
    cost: Int,
    active: Boolean,
    countryCode: String,
    ageLocked: Boolean = false,
    onToggle: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val tone = when {
        ageLocked -> Tone.MUTED
        active -> Tone.POSITIVE
        else -> Tone.NEUTRAL
    }

    LedgeCard(
        variant = if (active) LedgeCardVariant.TINTED else LedgeCardVariant.RAISED,
        tone = tone,
        hasLedge = !ageLocked,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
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
                if (active) {
                    StatusPill(
                        label = stringResource(R.string.health_sub_active),
                        tone = Tone.POSITIVE
                    )
                } else if (ageLocked) {
                    AgeLockChip(requiredAge = 18, unlocked = false)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TagChip(
                    label = stringResource(R.string.health_yearly_fmt, formatMoney(cost, countryCode)),
                    tone = Tone.BRAND,
                    leadingIcon = AppIcons.Money
                )

                if (!ageLocked) {
                    LedgeButton(
                        text = stringResource(if (active) R.string.health_sub_cancel else R.string.health_sub_enroll),
                        onClick = onToggle,
                        variant = if (active) LedgeButtonVariant.DANGER else LedgeButtonVariant.SECONDARY,
                        tone = if (active) Tone.DANGER else Tone.BRAND,
                        size = LedgeButtonSize.SMALL
                    )
                }
            }
        }
    }
}
