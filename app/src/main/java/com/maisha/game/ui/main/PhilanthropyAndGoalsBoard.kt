package com.maisha.game.ui.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.PetCatalog
import com.maisha.game.data.model.BucketGoalKind
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.PetSpecies
import com.maisha.game.domain.ActionFamily
import com.maisha.game.domain.ActionQuestHints
import com.maisha.game.domain.BucketListEngine
import com.maisha.game.domain.LeisureActivity
import com.maisha.game.domain.LeisureEngine
import com.maisha.game.domain.YearQuest
import com.maisha.game.ui.components.ActionCard
import com.maisha.game.ui.components.ActionCardAccent
import com.maisha.game.ui.components.ActivityRiskLevel
import com.maisha.game.ui.kit.SectionHeader
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.theme.ActionCategoryIcon
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney

/**
 * Standard [SheetScaffold] host for Philanthropy & Bucket Goals (`Column + verticalScroll`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhilanthropyGoalsSheet(
    character: Character,
    showPhilanthropy: Boolean,
    showBucketList: Boolean,
    donationAmounts: List<Int>,
    yearQuests: List<YearQuest>,
    onVolunteer: () -> Unit,
    onDonate: (Int) -> Unit,
    onAdoptBucketGoal: (String) -> Unit,
    onDismiss: () -> Unit
) {
    SheetScaffold(
        title = stringResource(R.string.act_cat_philanthropy_title),
        subtitle = stringResource(R.string.act_cat_philanthropy_desc),
        leadingIcon = AppIcons.forActionCategory(ActionCategoryIcon.PHILANTHROPY),
        tone = Tone.WARM,
        context = com.maisha.game.ui.theme.MaishaContext.LEGACY,
        onDismiss = onDismiss
    ) {
        PhilanthropyGoalsBoard(
            character = character,
            showPhilanthropy = showPhilanthropy,
            showBucketList = showBucketList,
            donationAmounts = donationAmounts,
            yearQuests = yearQuests,
            onVolunteer = onVolunteer,
            onDonate = onDonate,
            onAdoptBucketGoal = onAdoptBucketGoal
        )
    }
}

@Composable
fun PhilanthropyGoalsBoard(
    character: Character,
    showPhilanthropy: Boolean,
    showBucketList: Boolean,
    donationAmounts: List<Int>,
    yearQuests: List<YearQuest>,
    onVolunteer: () -> Unit,
    onDonate: (Int) -> Unit,
    onAdoptBucketGoal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val bucketEngine = remember { BucketListEngine() }
    val questHintLabel = stringResource(R.string.action_quest_hint)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showPhilanthropy) {
            SectionHeader(
                title = stringResource(R.string.act_cat_philanthropy_title),
                icon = AppIcons.forActionCategory(ActionCategoryIcon.PHILANTHROPY),
                tone = Tone.POSITIVE
            )
            ActionCard(
                icon = AppIcons.Happiness,
                title = stringResource(R.string.btn_volunteer),
                description = stringResource(R.string.volunteer_desc),
                outcomePromise = stringResource(R.string.meta_free_karma),
                energyCost = 1,
                accent = ActionCardAccent.CARE,
                questHint = if (ActionQuestHints.anyMatch(yearQuests, ActionFamily.VOLUNTEER)) questHintLabel else null,
                onClick = onVolunteer
            )
            donationAmounts.forEach { amount ->
                val canAfford = character.stats.money >= amount
                val formatted = formatMoney(amount, character.countryCode)
                ActionCard(
                    icon = AppIcons.Money,
                    title = stringResource(R.string.btn_donate_amount, formatted),
                    description = stringResource(R.string.donate_desc),
                    outcomePromise = stringResource(R.string.action_promise_philanthropy),
                    cashCost = formatted,
                    cashAffordable = canAfford,
                    enabled = canAfford,
                    accent = ActionCardAccent.CARE,
                    questHint = if (ActionQuestHints.anyMatch(yearQuests, ActionFamily.DONATE)) questHintLabel else null,
                    onClick = { if (canAfford) onDonate(amount) }
                )
            }
        }

        if (showBucketList) {
            SectionHeader(
                title = stringResource(R.string.section_bucket_list),
                icon = AppIcons.forActionCategory(ActionCategoryIcon.BUCKET_GOALS),
                tone = Tone.WARM
            )

            character.bucketList.filter { !it.completed }.forEach { goal ->
                ActionCard(
                    icon = AppIcons.Smarts,
                    title = bucketTitle(goal.kind),
                    description = bucketDescription(goal.kind),
                    outcomePromise = stringResource(R.string.format_bucket_in_progress, bucketTitle(goal.kind)),
                    enabled = false,
                    accent = ActionCardAccent.GOLD,
                    onClick = {}
                )
            }

            bucketEngine.availableTemplates(character).forEach { template ->
                val cost = EconomyScaler.scaleAmount(template.commitmentKenya, character.countryCode)
                val canAfford = character.stats.money >= cost
                val formattedCost = formatMoney(cost, character.countryCode)
                ActionCard(
                    icon = AppIcons.forActionCategory(ActionCategoryIcon.BUCKET_GOALS),
                    title = bucketTitle(template.kind),
                    description = bucketDescription(template.kind),
                    cashCost = formattedCost,
                    cashAffordable = canAfford,
                    enabled = canAfford,
                    accent = ActionCardAccent.GOLD,
                    onClick = { if (canAfford) onAdoptBucketGoal(template.id) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

/**
 * Standard [SheetScaffold] host for Childhood & Youth actions (`Column + verticalScroll`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChildhoodActionsSheet(
    character: Character,
    leisureEngine: LeisureEngine,
    leisureActivities: List<LeisureActivity>,
    showStudySession: Boolean,
    yearQuests: List<YearQuest>,
    onPerformStudySession: () -> Unit,
    onSelectLeisure: (LeisureActivity) -> Unit,
    onDismiss: () -> Unit
) {
    val questHintLabel = stringResource(R.string.action_quest_hint)
    val childhoodActivities = remember(leisureActivities) {
        listOf(
            LeisureActivity.PLAY_WITH_TOYS,
            LeisureActivity.THROW_TANTRUM,
            LeisureActivity.ASK_ALLOWANCE,
            LeisureActivity.CHILDHOOD_HOBBY,
            LeisureActivity.CHORES,
            LeisureActivity.SNEAK_OUT,
            LeisureActivity.MALL_HANGOUT,
            LeisureActivity.GAMING_MARATHON
        ).filter { it in leisureActivities }
    }

    SheetScaffold(
        title = stringResource(R.string.act_cat_childhood_title),
        subtitle = if (character.age <= 2) {
            stringResource(R.string.action_subtitle_childhood_infancy)
        } else {
            stringResource(R.string.act_cat_childhood_desc)
        },
        leadingIcon = AppIcons.forActionCategory(ActionCategoryIcon.CHILDHOOD),
        tone = Tone.POSITIVE,
        context = com.maisha.game.ui.theme.MaishaContext.FAMILY,
        onDismiss = onDismiss
    ) {
        if (showStudySession) {
            ActionCard(
                icon = AppIcons.Education,
                title = stringResource(R.string.action_study_session_title),
                description = stringResource(R.string.action_study_session_desc),
                outcomePromise = stringResource(R.string.study_effort_hard),
                energyCost = 1,
                accent = ActionCardAccent.CARE,
                questHint = if (ActionQuestHints.anyMatch(yearQuests, ActionFamily.STUDY)) questHintLabel else null,
                onClick = onPerformStudySession
            )
        }

        childhoodActivities.forEach { activity ->
            val cost = leisureEngine.cost(activity, character.countryCode)
            val isChores = activity == LeisureActivity.CHORES
            val canAfford = isChores || character.stats.money >= cost
            val formattedCost = if (isChores) {
                stringResource(R.string.meta_earn_cash)
            } else {
                formatMoney(cost, character.countryCode)
            }
            ActionCard(
                icon = AppIcons.Happiness,
                title = leisureTitle(activity),
                description = leisureDescription(activity),
                outcomePromise = leisureEffectLabel(activity),
                cashCost = if (isChores) null else formattedCost,
                cashAffordable = canAfford,
                riskLevel = if (activity == LeisureActivity.SNEAK_OUT) ActivityRiskLevel.MODERATE else ActivityRiskLevel.SAFE,
                enabled = canAfford,
                accent = ActionCardAccent.CARE,
                questHint = if (ActionQuestHints.anyMatch(yearQuests, ActionFamily.LEISURE)) questHintLabel else null,
                onClick = { if (canAfford) onSelectLeisure(activity) }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

/**
 * Standard [SheetScaffold] host for Pet & Child Adoption actions (`Column + verticalScroll`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoveFamilyAdoptionSheet(
    character: Character,
    showAdoptPetActions: Boolean,
    showAdoptChild: Boolean,
    onSelectPet: (PetSpecies) -> Unit,
    onSelectAdoptChild: () -> Unit,
    onDismiss: () -> Unit
) {
    SheetScaffold(
        title = stringResource(R.string.act_cat_adoption_title),
        subtitle = stringResource(R.string.act_cat_adoption_desc),
        leadingIcon = AppIcons.forActionCategory(ActionCategoryIcon.LOVE_FAMILY),
        tone = Tone.BRAND,
        context = com.maisha.game.ui.theme.MaishaContext.FAMILY,
        onDismiss = onDismiss
    ) {
        if (showAdoptPetActions) {
            PetCatalog.getAll().forEach { entry ->
                val adoptionCost = EconomyScaler.scaleAmount(entry.adoptionFee, character.countryCode)
                val yearlyCost = EconomyScaler.scaleAmount(entry.yearlyUpkeep, character.countryCode)
                val canAfford = character.stats.money >= adoptionCost
                ActionCard(
                    icon = AppIcons.Family,
                    title = adoptPetTitle(entry.species),
                    description = adoptPetDescription(entry.species),
                    outcomePromise = stringResource(
                        R.string.format_pet_adoption_cost,
                        formatMoney(adoptionCost, character.countryCode),
                        formatMoney(yearlyCost, character.countryCode)
                    ),
                    cashCost = formatMoney(adoptionCost, character.countryCode),
                    cashAffordable = canAfford,
                    enabled = canAfford,
                    onClick = { if (canAfford) onSelectPet(entry.species) }
                )
            }
        }
        if (showAdoptChild) {
            ActionCard(
                icon = AppIcons.Family,
                title = stringResource(R.string.btn_adopt_child),
                description = stringResource(R.string.dialog_adopt_child_body),
                outcomePromise = stringResource(R.string.action_promise_adoption),
                accent = ActionCardAccent.CARE,
                onClick = onSelectAdoptChild
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun bucketTitle(kind: BucketGoalKind): String = when (kind) {
    BucketGoalKind.OWN_HOME -> stringResource(R.string.bucket_own_home_title)
    BucketGoalKind.REACH_FAME -> stringResource(R.string.bucket_reach_fame_title)
    BucketGoalKind.START_BUSINESS -> stringResource(R.string.bucket_start_business_title)
    BucketGoalKind.WIN_OFFICE -> stringResource(R.string.bucket_win_office_title)
    BucketGoalKind.RAISE_CHILD -> stringResource(R.string.bucket_raise_child_title)
    BucketGoalKind.HIT_WEALTH -> stringResource(R.string.bucket_hit_wealth_title)
    BucketGoalKind.MASTER_SKILL -> stringResource(R.string.bucket_master_skill_title)
}

@Composable
private fun bucketDescription(kind: BucketGoalKind): String = when (kind) {
    BucketGoalKind.OWN_HOME -> stringResource(R.string.bucket_own_home_desc)
    BucketGoalKind.REACH_FAME -> stringResource(R.string.bucket_reach_fame_desc)
    BucketGoalKind.START_BUSINESS -> stringResource(R.string.bucket_start_business_desc)
    BucketGoalKind.WIN_OFFICE -> stringResource(R.string.bucket_win_office_desc)
    BucketGoalKind.RAISE_CHILD -> stringResource(R.string.bucket_raise_child_desc)
    BucketGoalKind.HIT_WEALTH -> stringResource(R.string.bucket_hit_wealth_desc)
    BucketGoalKind.MASTER_SKILL -> stringResource(R.string.bucket_master_skill_desc)
}

@Composable
internal fun adoptPetTitle(species: PetSpecies): String = when (species) {
    PetSpecies.DOG -> stringResource(R.string.pet_species_dog)
    PetSpecies.CAT -> stringResource(R.string.pet_species_cat)
    PetSpecies.BIRD -> stringResource(R.string.pet_species_bird)
    PetSpecies.FISH -> stringResource(R.string.pet_species_fish)
    PetSpecies.EXOTIC -> stringResource(R.string.pet_species_exotic)
}

@Composable
internal fun adoptPetDescription(species: PetSpecies): String = when (species) {
    PetSpecies.DOG -> stringResource(R.string.pet_adopt_dog_desc)
    PetSpecies.CAT -> stringResource(R.string.pet_adopt_cat_desc)
    PetSpecies.BIRD -> stringResource(R.string.pet_adopt_bird_desc)
    PetSpecies.FISH -> stringResource(R.string.pet_adopt_fish_desc)
    PetSpecies.EXOTIC -> stringResource(R.string.pet_adopt_exotic_desc)
}
