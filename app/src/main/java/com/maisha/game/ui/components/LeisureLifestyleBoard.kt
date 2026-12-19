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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.model.AssetType
import com.maisha.game.data.model.Character
import com.maisha.game.domain.LeisureActivity
import com.maisha.game.domain.LeisureEngine
import com.maisha.game.domain.LeisurePayoffs
import com.maisha.game.ui.kit.AgeLockChip
import com.maisha.game.ui.kit.DeltaChip
import com.maisha.game.ui.kit.EmptyState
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

private enum class LeisureCategory {
    VACATIONS,
    HOBBIES,
    WELLNESS,
    LUXURY
}

/**
 * Standard [SheetScaffold] host for [LeisureLifestyleBoard] (`Column + verticalScroll`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeisureLifestyleBoardSheet(
    character: Character,
    onPerformLeisure: (LeisureActivity) -> Unit,
    onDismiss: () -> Unit
) {
    SheetScaffold(
        title = stringResource(R.string.act_cat_mind_body_title),
        subtitle = stringResource(R.string.act_cat_mind_body_desc),
        leadingIcon = AppIcons.forActionCategory(ActionCategoryIcon.MIND_BODY),
        tone = Tone.POSITIVE,
        context = com.maisha.game.ui.theme.MaishaContext.LEISURE,
        onDismiss = onDismiss
    ) {
        LeisureLifestyleBoard(
            character = character,
            onPerformLeisure = onPerformLeisure,
            onDismiss = onDismiss
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LeisureLifestyleBoard(
    character: Character,
    onPerformLeisure: (LeisureActivity) -> Unit,
    @Suppress("UNUSED_PARAMETER") onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val leisureEngine = remember { LeisureEngine() }
    var selectedCategory by remember { mutableStateOf(LeisureCategory.VACATIONS) }
    var activityToConfirm by remember { mutableStateOf<LeisureActivity?>(null) }

    val categoryActivities = remember(selectedCategory, character.age, character.assets) {
        when (selectedCategory) {
            LeisureCategory.VACATIONS -> listOf(
                LeisureActivity.WEEKEND_RETREAT,
                LeisureActivity.NATURE_DAY,
                LeisureActivity.CITY_SHOW,
                LeisureActivity.NIGHT_OUT,
                LeisureActivity.PARK_CAREGIVER,
                LeisureActivity.PLAYGROUND,
                LeisureActivity.STORYTIME
            )
            LeisureCategory.HOBBIES -> listOf(
                LeisureActivity.VISIT_MUSEUM,
                LeisureActivity.LIBRARY_VISIT,
                LeisureActivity.MEMOIR_WRITING,
                LeisureActivity.CHILDHOOD_HOBBY,
                LeisureActivity.STUDY_BUDDY,
                LeisureActivity.PLAY_WITH_TOYS,
                LeisureActivity.GAMING_MARATHON,
                LeisureActivity.MALL_HANGOUT,
                LeisureActivity.SNEAK_OUT,
                LeisureActivity.CHORES
            )
            LeisureCategory.WELLNESS -> listOf(
                LeisureActivity.SPA_DAY,
                LeisureActivity.MEDITATION,
                LeisureActivity.ANNUAL_CHECKUP,
                LeisureActivity.REUNION_DINNER,
                LeisureActivity.COMMUNITY_CLUB,
                LeisureActivity.GRANDKIDS_DAY,
                LeisureActivity.NAP_ROUTINE,
                LeisureActivity.PLAYDATE,
                LeisureActivity.THROW_TANTRUM,
                LeisureActivity.ASK_ALLOWANCE
            )
            LeisureCategory.LUXURY -> listOf(
                LeisureActivity.YACHT_DAY,
                LeisureActivity.PRIVATE_JET_TRIP
            )
        }
    }

    val confirmTarget = activityToConfirm

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (confirmTarget != null) {
            val cost = leisureEngine.cost(confirmTarget, character.countryCode)
            val canAfford = cost == 0 || character.stats.money >= cost
            val title = activityDisplayName(confirmTarget)
            val description = activityDescription(confirmTarget)
            val payoffs = leisureEngine.getPayoffs(confirmTarget, character.countryCode)
            val isSneakRisk = confirmTarget == LeisureActivity.SNEAK_OUT

            LedgeCard(
                variant = LedgeCardVariant.TINTED,
                tone = if (isSneakRisk) Tone.WARNING else Tone.POSITIVE,
                hasLedge = true,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = title,
                        subtitle = stringResource(R.string.leisure_confirm_subtitle),
                        icon = activityIcon(confirmTarget),
                        tone = if (isSneakRisk) Tone.WARNING else Tone.POSITIVE
                    )

                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.inkPrimary
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PriceChip(
                            formattedPrice = if (cost > 0) formatMoney(cost, character.countryCode) else stringResource(R.string.leisure_free),
                            affordable = canAfford
                        )
                        if (isSneakRisk) {
                            RiskChip(riskLevel = ActivityRiskLevel.MODERATE)
                            StatusPill(
                                label = stringResource(R.string.action_odds_coin_flip),
                                tone = Tone.WARNING
                            )
                        }
                        if (payoffs.happinessDelta != 0) {
                            DeltaChip(
                                delta = payoffs.happinessDelta,
                                formattedDelta = "${if (payoffs.happinessDelta > 0) "+" else ""}${payoffs.happinessDelta} ${stringResource(R.string.life_stat_short_happy)}"
                            )
                        }
                        if (payoffs.healthDelta != 0) {
                            DeltaChip(
                                delta = payoffs.healthDelta,
                                formattedDelta = "${if (payoffs.healthDelta > 0) "+" else ""}${payoffs.healthDelta} ${stringResource(R.string.life_stat_short_health)}"
                            )
                        }
                        if (payoffs.smartsDelta != 0) {
                            DeltaChip(
                                delta = payoffs.smartsDelta,
                                formattedDelta = "+${payoffs.smartsDelta} ${stringResource(R.string.life_stat_short_smarts)}"
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LedgeButton(
                            text = stringResource(R.string.btn_cancel),
                            onClick = { activityToConfirm = null },
                            variant = LedgeButtonVariant.SECONDARY,
                            size = LedgeButtonSize.MEDIUM,
                            modifier = Modifier.weight(1f)
                        )
                        LedgeButton(
                            text = stringResource(R.string.btn_leisure_go),
                            onClick = {
                                activityToConfirm = null
                                onPerformLeisure(confirmTarget)
                            },
                            enabled = canAfford,
                            variant = LedgeButtonVariant.PRIMARY,
                            tone = if (isSneakRisk) Tone.WARNING else Tone.POSITIVE,
                            size = LedgeButtonSize.MEDIUM,
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                }
            }
        } else {
            RestRecreationHeaderCard(character = character)

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TagChip(
                    label = stringResource(R.string.tab_leisure_vacations),
                    selected = selectedCategory == LeisureCategory.VACATIONS,
                    tone = Tone.POSITIVE,
                    onClick = { selectedCategory = LeisureCategory.VACATIONS }
                )
                TagChip(
                    label = stringResource(R.string.tab_leisure_hobbies),
                    selected = selectedCategory == LeisureCategory.HOBBIES,
                    tone = Tone.BRAND,
                    onClick = { selectedCategory = LeisureCategory.HOBBIES }
                )
                TagChip(
                    label = stringResource(R.string.tab_leisure_wellness),
                    selected = selectedCategory == LeisureCategory.WELLNESS,
                    tone = Tone.INFO,
                    onClick = { selectedCategory = LeisureCategory.WELLNESS }
                )
                TagChip(
                    label = stringResource(R.string.tab_leisure_luxury),
                    selected = selectedCategory == LeisureCategory.LUXURY,
                    tone = Tone.WARM,
                    onClick = { selectedCategory = LeisureCategory.LUXURY }
                )
            }

            LedgeCard(
                variant = LedgeCardVariant.SUNKEN,
                tone = Tone.NEUTRAL,
                hasLedge = false,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                val subtitleRes = when (selectedCategory) {
                    LeisureCategory.VACATIONS -> R.string.category_vacations_desc
                    LeisureCategory.HOBBIES -> R.string.category_hobbies_desc
                    LeisureCategory.WELLNESS -> R.string.category_wellness_desc
                    LeisureCategory.LUXURY -> R.string.category_luxury_desc
                }
                Text(
                    text = stringResource(subtitleRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
            }

            val displayedActivities = remember(categoryActivities, character.age, character.criminalRecord.currentlyIncarcerated) {
                categoryActivities.filter { activity ->
                    leisureEngine.isEligible(character, activity) ||
                        (character.age >= LeisureEngine.ADULT_LEISURE_MIN_AGE &&
                            (activity == LeisureActivity.YACHT_DAY || activity == LeisureActivity.PRIVATE_JET_TRIP))
                }
            }

            if (displayedActivities.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.act_cat_mind_body_title),
                    body = stringResource(R.string.leisure_none_in_category),
                    icon = AppIcons.Travel,
                    tone = Tone.POSITIVE
                )
            } else {
                displayedActivities.forEach { activity ->
                    key(activity.name) {
                        val eligible = leisureEngine.isEligible(character, activity)
                        val cost = leisureEngine.cost(activity, character.countryCode)
                        val canAfford = cost == 0 || character.stats.money >= cost
                        val hasRequiredAsset = when (activity) {
                            LeisureActivity.YACHT_DAY -> character.assets.any { it.type == AssetType.BOAT }
                            LeisureActivity.PRIVATE_JET_TRIP -> character.assets.any { it.type == AssetType.PRIVATE_JET }
                            else -> true
                        }
                        val payoffs = leisureEngine.getPayoffs(activity, character.countryCode)

                        LeisureActivityCard(
                            activity = activity,
                            cost = cost,
                            countryCode = character.countryCode,
                            eligible = eligible,
                            canAfford = canAfford,
                            hasRequiredAsset = hasRequiredAsset,
                            payoffs = payoffs,
                            onSelect = { activityToConfirm = activity }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun RestRecreationHeaderCard(character: Character) {
    val tokens = MaishaKitTheme.tokens
    val warmColors = tokens.resolve(Tone.WARM)

    LedgeCard(
        variant = LedgeCardVariant.TINTED,
        tone = Tone.WARM,
        hasLedge = true,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(warmColors.container)
                            .border(BorderStroke(1.dp, warmColors.border), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Travel,
                            contentDescription = null,
                            tint = warmColors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.leisure_rr_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = stringResource(R.string.leisure_rr_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                PriceChip(
                    formattedPrice = formatMoney(character.stats.money, character.countryCode),
                    affordable = true
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    StatBar(
                        label = stringResource(R.string.life_stat_short_happy),
                        value = character.stats.happiness,
                        icon = AppIcons.Happiness
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    StatBar(
                        label = stringResource(R.string.life_stat_short_health),
                        value = character.stats.health,
                        icon = AppIcons.Health
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LeisureActivityCard(
    activity: LeisureActivity,
    cost: Int,
    countryCode: String,
    eligible: Boolean,
    canAfford: Boolean,
    hasRequiredAsset: Boolean,
    payoffs: LeisurePayoffs,
    onSelect: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val enabled = eligible && canAfford && hasRequiredAsset
    val icon = activityIcon(activity)
    val tone = if (enabled) Tone.BRAND else Tone.MUTED
    val toneColors = tokens.resolve(tone)

    LedgeCard(
        variant = if (enabled) LedgeCardVariant.RAISED else LedgeCardVariant.FLAT,
        tone = if (enabled) Tone.NEUTRAL else Tone.MUTED,
        hasLedge = enabled,
        contentPadding = PaddingValues(14.dp),
        onClick = { if (enabled) onSelect() },
        enabled = enabled
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(toneColors.container)
                        .border(BorderStroke(1.dp, toneColors.border), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = toneColors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = activityDisplayName(activity),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (enabled) tokens.inkPrimary else tokens.inkTertiary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activityDescription(activity),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                LedgeButton(
                    text = stringResource(R.string.leisure_go_btn),
                    onClick = onSelect,
                    enabled = enabled,
                    variant = LedgeButtonVariant.PRIMARY,
                    size = LedgeButtonSize.SMALL
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PriceChip(
                    formattedPrice = if (cost > 0) formatMoney(cost, countryCode) else stringResource(R.string.leisure_free),
                    affordable = canAfford
                )

                if (activity == LeisureActivity.SNEAK_OUT) {
                    RiskChip(riskLevel = ActivityRiskLevel.MODERATE)
                }

                if (payoffs.happinessDelta > 0) {
                    DeltaChip(
                        delta = payoffs.happinessDelta,
                        formattedDelta = "+${payoffs.happinessDelta} ${stringResource(R.string.life_stat_short_happy)}"
                    )
                }

                if (payoffs.healthDelta != 0) {
                    DeltaChip(
                        delta = payoffs.healthDelta,
                        formattedDelta = "${if (payoffs.healthDelta > 0) "+" else ""}${payoffs.healthDelta} ${stringResource(R.string.life_stat_short_health)}"
                    )
                }

                if (payoffs.smartsDelta > 0) {
                    DeltaChip(
                        delta = payoffs.smartsDelta,
                        formattedDelta = "+${payoffs.smartsDelta} ${stringResource(R.string.life_stat_short_smarts)}"
                    )
                }

                if (payoffs.cashEarned > 0) {
                    DeltaChip(
                        delta = payoffs.cashEarned,
                        formattedDelta = "+${formatMoney(payoffs.cashEarned, countryCode)}"
                    )
                }

                if (!hasRequiredAsset) {
                    val assetName = if (activity == LeisureActivity.YACHT_DAY) {
                        stringResource(R.string.badge_asset_boat)
                    } else {
                        stringResource(R.string.badge_asset_jet)
                    }
                    StatusPill(
                        label = stringResource(R.string.badge_requires_asset, assetName),
                        tone = Tone.DANGER,
                        leadingIcon = AppIcons.Lock
                    )
                } else if (!eligible) {
                    AgeLockChip(
                        requiredAge = LeisureEngine.ADULT_LEISURE_MIN_AGE,
                        unlocked = false
                    )
                }
            }
        }
    }
}

@Composable
private fun activityDisplayName(activity: LeisureActivity): String = when (activity) {
    LeisureActivity.WEEKEND_RETREAT -> stringResource(R.string.leisure_weekend_retreat_title)
    LeisureActivity.NATURE_DAY -> stringResource(R.string.leisure_nature_day_title)
    LeisureActivity.CITY_SHOW -> stringResource(R.string.leisure_city_show_title)
    LeisureActivity.NIGHT_OUT -> stringResource(R.string.leisure_night_out_title)
    LeisureActivity.PARK_CAREGIVER -> stringResource(R.string.leisure_park_caregiver_title)
    LeisureActivity.PLAYGROUND -> stringResource(R.string.leisure_playground_title)
    LeisureActivity.STORYTIME -> stringResource(R.string.leisure_storytime_title)
    LeisureActivity.VISIT_MUSEUM -> stringResource(R.string.leisure_museum_title)
    LeisureActivity.LIBRARY_VISIT -> stringResource(R.string.leisure_library_title)
    LeisureActivity.MEMOIR_WRITING -> stringResource(R.string.leisure_memoir_title)
    LeisureActivity.CHILDHOOD_HOBBY -> stringResource(R.string.leisure_childhood_hobby_title)
    LeisureActivity.STUDY_BUDDY -> stringResource(R.string.leisure_study_buddy_title)
    LeisureActivity.PLAY_WITH_TOYS -> stringResource(R.string.leisure_play_toys_title)
    LeisureActivity.GAMING_MARATHON -> stringResource(R.string.leisure_gaming_marathon_title)
    LeisureActivity.MALL_HANGOUT -> stringResource(R.string.leisure_mall_hangout_title)
    LeisureActivity.SNEAK_OUT -> stringResource(R.string.leisure_sneak_out_title)
    LeisureActivity.CHORES -> stringResource(R.string.leisure_chores_title)
    LeisureActivity.MEDITATION -> stringResource(R.string.leisure_meditation_title)
    LeisureActivity.SPA_DAY -> stringResource(R.string.leisure_spa_day_title)
    LeisureActivity.ANNUAL_CHECKUP -> stringResource(R.string.leisure_checkup_title)
    LeisureActivity.REUNION_DINNER -> stringResource(R.string.leisure_reunion_dinner_title)
    LeisureActivity.COMMUNITY_CLUB -> stringResource(R.string.leisure_community_club_title)
    LeisureActivity.GRANDKIDS_DAY -> stringResource(R.string.leisure_grandkids_day_title)
    LeisureActivity.NAP_ROUTINE -> stringResource(R.string.leisure_nap_routine_title)
    LeisureActivity.PLAYDATE -> stringResource(R.string.leisure_playdate_title)
    LeisureActivity.THROW_TANTRUM -> stringResource(R.string.leisure_throw_tantrum_title)
    LeisureActivity.ASK_ALLOWANCE -> stringResource(R.string.leisure_ask_allowance_title)
    LeisureActivity.YACHT_DAY -> stringResource(R.string.leisure_yacht_day_title)
    LeisureActivity.PRIVATE_JET_TRIP -> stringResource(R.string.leisure_private_jet_title)
}

@Composable
private fun activityDescription(activity: LeisureActivity): String = when (activity) {
    LeisureActivity.WEEKEND_RETREAT -> stringResource(R.string.leisure_weekend_retreat_desc)
    LeisureActivity.NATURE_DAY -> stringResource(R.string.leisure_nature_day_desc)
    LeisureActivity.CITY_SHOW -> stringResource(R.string.leisure_city_show_desc)
    LeisureActivity.NIGHT_OUT -> stringResource(R.string.leisure_night_out_desc)
    LeisureActivity.PARK_CAREGIVER -> stringResource(R.string.leisure_park_caregiver_desc)
    LeisureActivity.PLAYGROUND -> stringResource(R.string.leisure_playground_desc)
    LeisureActivity.STORYTIME -> stringResource(R.string.leisure_storytime_desc)
    LeisureActivity.VISIT_MUSEUM -> stringResource(R.string.leisure_museum_desc)
    LeisureActivity.LIBRARY_VISIT -> stringResource(R.string.leisure_library_desc)
    LeisureActivity.MEMOIR_WRITING -> stringResource(R.string.leisure_memoir_desc)
    LeisureActivity.CHILDHOOD_HOBBY -> stringResource(R.string.leisure_childhood_hobby_desc)
    LeisureActivity.STUDY_BUDDY -> stringResource(R.string.leisure_study_buddy_desc)
    LeisureActivity.PLAY_WITH_TOYS -> stringResource(R.string.leisure_play_toys_desc)
    LeisureActivity.GAMING_MARATHON -> stringResource(R.string.leisure_gaming_marathon_desc)
    LeisureActivity.MALL_HANGOUT -> stringResource(R.string.leisure_mall_hangout_desc)
    LeisureActivity.SNEAK_OUT -> stringResource(R.string.leisure_sneak_out_desc)
    LeisureActivity.CHORES -> stringResource(R.string.leisure_chores_desc)
    LeisureActivity.MEDITATION -> stringResource(R.string.leisure_meditation_desc)
    LeisureActivity.SPA_DAY -> stringResource(R.string.leisure_spa_day_desc)
    LeisureActivity.ANNUAL_CHECKUP -> stringResource(R.string.leisure_checkup_desc)
    LeisureActivity.REUNION_DINNER -> stringResource(R.string.leisure_reunion_dinner_desc)
    LeisureActivity.COMMUNITY_CLUB -> stringResource(R.string.leisure_community_club_desc)
    LeisureActivity.GRANDKIDS_DAY -> stringResource(R.string.leisure_grandkids_day_desc)
    LeisureActivity.NAP_ROUTINE -> stringResource(R.string.leisure_nap_routine_desc)
    LeisureActivity.PLAYDATE -> stringResource(R.string.leisure_playdate_desc)
    LeisureActivity.THROW_TANTRUM -> stringResource(R.string.leisure_throw_tantrum_desc)
    LeisureActivity.ASK_ALLOWANCE -> stringResource(R.string.leisure_ask_allowance_desc)
    LeisureActivity.YACHT_DAY -> stringResource(R.string.leisure_yacht_day_desc)
    LeisureActivity.PRIVATE_JET_TRIP -> stringResource(R.string.leisure_private_jet_desc)
}

private fun activityIcon(activity: LeisureActivity): ImageVector = when (activity) {
    LeisureActivity.WEEKEND_RETREAT,
    LeisureActivity.NATURE_DAY,
    LeisureActivity.CITY_SHOW -> AppIcons.Travel
    LeisureActivity.NIGHT_OUT -> AppIcons.SpendTime
    LeisureActivity.PARK_CAREGIVER,
    LeisureActivity.PLAYGROUND,
    LeisureActivity.PLAY_WITH_TOYS,
    LeisureActivity.PLAYDATE -> AppIcons.Family
    LeisureActivity.STORYTIME,
    LeisureActivity.LIBRARY_VISIT,
    LeisureActivity.STUDY_BUDDY,
    LeisureActivity.MEMOIR_WRITING -> AppIcons.Smarts
    LeisureActivity.VISIT_MUSEUM -> AppIcons.Looks
    LeisureActivity.CHILDHOOD_HOBBY,
    LeisureActivity.GAMING_MARATHON,
    LeisureActivity.MALL_HANGOUT -> AppIcons.Happiness
    LeisureActivity.SNEAK_OUT,
    LeisureActivity.THROW_TANTRUM -> AppIcons.Mischief
    LeisureActivity.CHORES,
    LeisureActivity.ASK_ALLOWANCE -> AppIcons.Money
    LeisureActivity.MEDITATION,
    LeisureActivity.SPA_DAY,
    LeisureActivity.NAP_ROUTINE -> AppIcons.Peaceful
    LeisureActivity.ANNUAL_CHECKUP -> AppIcons.Health
    LeisureActivity.REUNION_DINNER,
    LeisureActivity.COMMUNITY_CLUB,
    LeisureActivity.GRANDKIDS_DAY -> AppIcons.Relationship
    LeisureActivity.YACHT_DAY,
    LeisureActivity.PRIVATE_JET_TRIP -> AppIcons.Wealth
}
