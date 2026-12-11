package com.maisha.game.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.JobPool
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.HustleType
import com.maisha.game.data.model.PartTimeJob
import com.maisha.game.data.model.SkillType
import com.maisha.game.data.model.TalentTraining
import com.maisha.game.domain.ActionFamily
import com.maisha.game.domain.ActionQuestHints
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.SkillEngine
import com.maisha.game.domain.SkillMasteryTier
import com.maisha.game.domain.SocialMediaEngine
import com.maisha.game.domain.YearQuest
import com.maisha.game.ui.components.ActionCard
import com.maisha.game.ui.components.ActionCardAccent
import com.maisha.game.ui.components.ActivityRiskLevel
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SectionHeader
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.StatBar
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.ActionCategoryIcon
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.icons.rounded.ChevronRight
import com.maisha.game.util.formatMoney

/**
 * Standard [SheetScaffold] host for [SkillsMasteryBoard] (`Column + verticalScroll`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkillsMasterySheet(
    character: Character,
    yearQuests: List<YearQuest>,
    onPracticeSkill: (SkillType) -> Unit,
    onTakeMasterclass: (SkillType) -> Unit,
    onShowcaseSkill: (SkillType) -> Unit,
    onDismiss: () -> Unit
) {
    SheetScaffold(
        title = stringResource(R.string.action_zone_grow_title),
        subtitle = stringResource(R.string.action_subtitle_practice_masterclasses),
        leadingIcon = AppIcons.forActionCategory(ActionCategoryIcon.SKILLS_MASTERY),
        tone = Tone.WARM,
        onDismiss = onDismiss
    ) {
        SkillsMasteryBoard(
            character = character,
            yearQuests = yearQuests,
            onPracticeSkill = onPracticeSkill,
            onTakeMasterclass = onTakeMasterclass,
            onShowcaseSkill = onShowcaseSkill
        )
    }
}

@Composable
fun SkillsMasteryBoard(
    character: Character,
    yearQuests: List<YearQuest>,
    onPracticeSkill: (SkillType) -> Unit,
    onTakeMasterclass: (SkillType) -> Unit,
    onShowcaseSkill: (SkillType) -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedSkill by rememberSaveable { mutableStateOf<String?>(SkillType.entries.first().name) }
    val masterclassCost = EconomyScaler.scaleAmount(
        SkillEngine.MASTERCLASS_BASE_COST_KENYA,
        character.countryCode
    )
    val questHintLabel = stringResource(R.string.action_quest_hint)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SkillType.entries.forEach { skillType ->
            val level = character.skills.find { it.type == skillType }?.level ?: 0
            CollapsibleSkillRow(
                skillType = skillType,
                level = level,
                expanded = expandedSkill == skillType.name,
                onToggleExpand = {
                    expandedSkill = if (expandedSkill == skillType.name) null else skillType.name
                },
                masterclassCost = masterclassCost,
                countryCode = character.countryCode,
                money = character.stats.money,
                canShowcase = level >= SkillEngine.TIER_MASTER_MIN && !character.skillShowcaseDoneThisYear,
                showcaseUsedThisYear = character.skillShowcaseDoneThisYear,
                practiceHint = if (ActionQuestHints.anyMatch(yearQuests, ActionFamily.SKILL_PRACTICE)) questHintLabel else null,
                showcaseHint = if (ActionQuestHints.anyMatch(yearQuests, ActionFamily.SKILL_SHOWCASE)) questHintLabel else null,
                onPractice = { onPracticeSkill(skillType) },
                onMasterclass = { onTakeMasterclass(skillType) },
                onShowcase = { onShowcaseSkill(skillType) }
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

/**
 * Standard [SheetScaffold] host for [SideHustlesBoard] (`Column + verticalScroll`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SideHustlesSheet(
    character: Character,
    careerEngine: CareerEngine,
    yearQuests: List<YearQuest>,
    showSocialMediaActions: Boolean,
    showJobsAndHustles: Boolean,
    showStudentPartTime: Boolean,
    showSideHustleActions: Boolean,
    onCreateSocialAccount: () -> Unit,
    onPostSocialContent: () -> Unit,
    onMonetizeSocialAccount: () -> Unit,
    onRestStudentEnergy: () -> Unit,
    onWorkPartTime: (PartTimeJob) -> Unit,
    onQuitPartTimeJob: () -> Unit,
    onExecuteSideHustle: (HustleType) -> Unit,
    onTrainTalent: (TalentTraining) -> Unit,
    onSignEndorsement: () -> Unit,
    onDropEndorsement: () -> Unit,
    onDismiss: () -> Unit
) {
    SheetScaffold(
        title = stringResource(R.string.section_jobs_side_hustles),
        subtitle = stringResource(R.string.action_subtitle_gigs_jobs),
        leadingIcon = AppIcons.forActionCategory(ActionCategoryIcon.SIDE_HUSTLES),
        tone = Tone.BRAND,
        onDismiss = onDismiss
    ) {
        SideHustlesBoard(
            character = character,
            careerEngine = careerEngine,
            yearQuests = yearQuests,
            showSocialMediaActions = showSocialMediaActions,
            showJobsAndHustles = showJobsAndHustles,
            showStudentPartTime = showStudentPartTime,
            showSideHustleActions = showSideHustleActions,
            onCreateSocialAccount = onCreateSocialAccount,
            onPostSocialContent = onPostSocialContent,
            onMonetizeSocialAccount = onMonetizeSocialAccount,
            onRestStudentEnergy = onRestStudentEnergy,
            onWorkPartTime = onWorkPartTime,
            onQuitPartTimeJob = onQuitPartTimeJob,
            onExecuteSideHustle = onExecuteSideHustle,
            onTrainTalent = onTrainTalent,
            onSignEndorsement = onSignEndorsement,
            onDropEndorsement = onDropEndorsement
        )
    }
}

@Composable
fun SideHustlesBoard(
    character: Character,
    careerEngine: CareerEngine,
    yearQuests: List<YearQuest>,
    showSocialMediaActions: Boolean,
    showJobsAndHustles: Boolean,
    showStudentPartTime: Boolean,
    showSideHustleActions: Boolean,
    onCreateSocialAccount: () -> Unit,
    onPostSocialContent: () -> Unit,
    onMonetizeSocialAccount: () -> Unit,
    onRestStudentEnergy: () -> Unit,
    onWorkPartTime: (PartTimeJob) -> Unit,
    onQuitPartTimeJob: () -> Unit,
    onExecuteSideHustle: (HustleType) -> Unit,
    onTrainTalent: (TalentTraining) -> Unit,
    onSignEndorsement: () -> Unit,
    onDropEndorsement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val questHintLabel = stringResource(R.string.action_quest_hint)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showSocialMediaActions) {
            if (!character.socialMedia.hasAccount) {
                ActionCard(
                    icon = AppIcons.Looks,
                    title = stringResource(R.string.btn_create_social_account),
                    description = stringResource(R.string.social_create_desc),
                    outcomePromise = stringResource(R.string.social_create_meta),
                    onClick = onCreateSocialAccount
                )
            } else {
                ActionCard(
                    icon = AppIcons.Looks,
                    title = stringResource(R.string.btn_post_social_update),
                    description = stringResource(R.string.social_post_desc),
                    outcomePromise = stringResource(
                        R.string.format_social_followers,
                        character.socialMedia.followers,
                        if (character.socialMedia.isVerified) stringResource(R.string.social_verified_badge) else ""
                    ),
                    usedThisYear = character.socialMedia.postDoneThisYear,
                    questHint = if (ActionQuestHints.anyMatch(yearQuests, ActionFamily.SOCIAL_POST)) questHintLabel else null,
                    onClick = onPostSocialContent
                )
                val canMonetize = character.socialMedia.followers >= SocialMediaEngine.MONETIZATION_FOLLOWER_THRESHOLD &&
                    !character.socialMedia.monetizedThisYear
                ActionCard(
                    icon = AppIcons.Money,
                    title = stringResource(R.string.btn_monetize_social),
                    description = stringResource(R.string.social_monetize_desc),
                    outcomePromise = when {
                        character.socialMedia.monetizedThisYear -> stringResource(R.string.msg_social_already_monetized)
                        character.socialMedia.followers < SocialMediaEngine.MONETIZATION_FOLLOWER_THRESHOLD ->
                            stringResource(R.string.format_social_monetize_req, SocialMediaEngine.MONETIZATION_FOLLOWER_THRESHOLD)
                        else -> stringResource(R.string.social_monetize_ready)
                    },
                    usedThisYear = character.socialMedia.monetizedThisYear,
                    enabled = canMonetize,
                    accent = ActionCardAccent.GOLD,
                    questHint = if (ActionQuestHints.anyMatch(yearQuests, ActionFamily.SOCIAL_MONETIZE)) questHintLabel else null,
                    onClick = onMonetizeSocialAccount
                )
            }
        }

        if (showJobsAndHustles) {
            val canRest = showStudentPartTime && !character.career.energyRestedThisYear && character.career.energyLevel < 95
            PartTimeEnergyHeader(
                character = character,
                showStudentHints = showStudentPartTime,
                canRest = canRest,
                onRestStudentEnergy = onRestStudentEnergy
            )
            if (character.career.activePartTimeJob != null) {
                ActivePartTimeManagementCard(
                    character = character,
                    careerEngine = careerEngine,
                    onQuitPartTimeJob = onQuitPartTimeJob
                )
            }
            if (showStudentPartTime) {
                PartTimeJob.entries.forEach { job ->
                    PartTimeJobMarketCard(
                        character = character,
                        careerEngine = careerEngine,
                        job = job,
                        onApply = { onWorkPartTime(job) }
                    )
                }
            }
            if (showSideHustleActions) {
                JobPool.getAllSideHustleTypes().forEach { hustleType ->
                    SideHustleActionCard(
                        character = character,
                        hustleType = hustleType,
                        questHint = if (ActionQuestHints.anyMatch(yearQuests, ActionFamily.SIDE_HUSTLE)) questHintLabel else null,
                        onClick = { onExecuteSideHustle(hustleType) }
                    )
                }
            }
        }

        if (character.alive &&
            character.age >= CareerEngine.MIN_TALENT_TRAINING_AGE &&
            !character.criminalRecord.currentlyIncarcerated &&
            !character.criminalRecord.awaitingTrial
        ) {
            SectionHeader(
                title = stringResource(R.string.action_zone_earn_title),
                icon = AppIcons.Career,
                tone = Tone.WARM
            )

            ActionCard(
                icon = AppIcons.Health,
                title = stringResource(R.string.btn_gym_session),
                description = stringResource(R.string.talent_athleticism, character.career.athleticism),
                usedThisYear = character.career.gymTrainedThisYear,
                enabled = !character.career.gymTrainedThisYear,
                accent = ActionCardAccent.CARE,
                onClick = { onTrainTalent(TalentTraining.GYM_SESSION) }
            )
            ActionCard(
                icon = AppIcons.Looks,
                title = stringResource(R.string.btn_music_lesson),
                description = stringResource(R.string.talent_musical, character.career.musicalTalent),
                usedThisYear = character.career.musicTrainedThisYear,
                enabled = !character.career.musicTrainedThisYear,
                accent = ActionCardAccent.GOLD,
                onClick = { onTrainTalent(TalentTraining.MUSIC_LESSON) }
            )
            ActionCard(
                icon = AppIcons.Money,
                title = stringResource(R.string.btn_street_busk),
                description = stringResource(R.string.fame_hub_hint),
                usedThisYear = character.career.talentGigDoneThisYear,
                enabled = !character.career.talentGigDoneThisYear,
                accent = ActionCardAccent.GOLD,
                onClick = { onTrainTalent(TalentTraining.STREET_BUSK) }
            )
            ActionCard(
                icon = AppIcons.Health,
                title = stringResource(R.string.btn_exhibition_match),
                description = stringResource(R.string.talent_athleticism, character.career.athleticism),
                usedThisYear = character.career.talentGigDoneThisYear,
                enabled = !character.career.talentGigDoneThisYear,
                accent = ActionCardAccent.CARE,
                onClick = { onTrainTalent(TalentTraining.EXHIBITION_MATCH) }
            )
            if (careerEngine.canSignEndorsement(character) || character.career.endorsementActive) {
                ActionCard(
                    icon = AppIcons.Money,
                    title = if (character.career.endorsementActive) {
                        stringResource(R.string.btn_drop_endorsement)
                    } else {
                        stringResource(R.string.btn_sign_endorsement)
                    },
                    description = if (character.career.endorsementActive) {
                        stringResource(R.string.endorsement_active, formatMoney(character.career.endorsementPayoutPerYear, character.countryCode))
                    } else {
                        stringResource(R.string.endorsement_none)
                    },
                    accent = ActionCardAccent.GOLD,
                    onClick = {
                        if (character.career.endorsementActive) onDropEndorsement() else onSignEndorsement()
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun CollapsibleSkillRow(
    skillType: SkillType,
    level: Int,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    masterclassCost: Int,
    countryCode: String,
    money: Int,
    canShowcase: Boolean,
    showcaseUsedThisYear: Boolean,
    practiceHint: String?,
    showcaseHint: String?,
    onPractice: () -> Unit,
    onMasterclass: () -> Unit,
    onShowcase: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val tier = SkillEngine.masteryTierOf(level)
    val (current, next) = SkillEngine.progressToNextTierOf(level)
    val tierLabel = skillTierLabel(tier)
    val progressLabel = if (tier == SkillMasteryTier.MASTER && level >= SkillEngine.MAX_SKILL_LEVEL) {
        stringResource(R.string.format_skill_tier_capped, tierLabel)
    } else {
        stringResource(R.string.format_skill_tier_progress, tierLabel, current, next)
    }
    val canAffordMasterclass = money >= masterclassCost
    val brandColors = tokens.resolve(Tone.BRAND)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LedgeCard(
            variant = if (expanded) LedgeCardVariant.TINTED else LedgeCardVariant.RAISED,
            tone = if (expanded) Tone.WARM else Tone.NEUTRAL,
            hasLedge = true,
            contentPadding = PaddingValues(14.dp),
            onClick = onToggleExpand
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(brandColors.container)
                                .border(BorderStroke(1.dp, brandColors.border), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.Smarts,
                                contentDescription = null,
                                tint = brandColors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = skillTypeLabel(skillType),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.inkPrimary
                            )
                            Text(
                                text = progressLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.brand.accent
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(label = tierLabel, tone = if (tier == SkillMasteryTier.MASTER) Tone.POSITIVE else Tone.WARM)
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = tokens.inkSecondary,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer { rotationZ = if (expanded) 90f else 0f }
                        )
                    }
                }

                if (expanded) {
                    StatBar(
                        label = tierLabel,
                        value = level,
                        icon = AppIcons.Smarts
                    )
                }
            }
        }

        if (expanded) {
            ActionCard(
                icon = AppIcons.Smarts,
                title = stringResource(R.string.btn_practice_skill),
                description = stringResource(R.string.skill_practice_desc),
                outcomePromise = stringResource(R.string.skill_practice_meta),
                energyCost = 1,
                questHint = practiceHint,
                onClick = onPractice
            )
            ActionCard(
                icon = AppIcons.Money,
                title = stringResource(R.string.btn_take_masterclass),
                description = stringResource(R.string.skill_masterclass_desc),
                cashCost = formatMoney(masterclassCost, countryCode),
                cashAffordable = canAffordMasterclass,
                enabled = canAffordMasterclass,
                accent = ActionCardAccent.GOLD,
                onClick = { if (canAffordMasterclass) onMasterclass() }
            )
            if (tier == SkillMasteryTier.MASTER) {
                ActionCard(
                    icon = AppIcons.Money,
                    title = stringResource(R.string.btn_showcase_skill),
                    description = stringResource(R.string.skill_showcase_desc),
                    outcomePromise = if (canShowcase) progressLabel else stringResource(R.string.msg_skill_showcase_done),
                    usedThisYear = showcaseUsedThisYear,
                    enabled = canShowcase,
                    accent = ActionCardAccent.GOLD,
                    questHint = showcaseHint,
                    onClick = { if (canShowcase) onShowcase() }
                )
            }
        }
    }
}

@Composable
private fun SideHustleActionCard(
    character: Character,
    hustleType: HustleType,
    questHint: String?,
    onClick: () -> Unit
) {
    val alreadyDone = character.career.sideHustleDoneThisYear
    val meetsPrerequisites = JobPool.meetsSideHustlePrerequisites(character, hustleType)
    val available = !alreadyDone && meetsPrerequisites
    val lockReason = if (!alreadyDone && !meetsPrerequisites) sideHustleRequirementLabel(hustleType) else null

    ActionCard(
        icon = AppIcons.Money,
        title = sideHustleTitle(hustleType),
        description = sideHustleDescription(hustleType),
        outcomePromise = stringResource(R.string.action_promise_earn_hustle),
        energyCost = 2,
        riskLevel = ActivityRiskLevel.LOW,
        usedThisYear = alreadyDone,
        lockReason = lockReason,
        enabled = available,
        accent = ActionCardAccent.GOLD,
        questHint = if (available) questHint else null,
        onClick = { if (available) onClick() }
    )
}

@Composable
internal fun skillTierLabel(tier: SkillMasteryTier): String = when (tier) {
    SkillMasteryTier.NOVICE -> stringResource(R.string.skill_tier_novice)
    SkillMasteryTier.ADEPT -> stringResource(R.string.skill_tier_adept)
    SkillMasteryTier.EXPERT -> stringResource(R.string.skill_tier_expert)
    SkillMasteryTier.MASTER -> stringResource(R.string.skill_tier_master)
}

@Composable
internal fun skillTypeLabel(type: SkillType): String = when (type) {
    SkillType.GUITAR -> stringResource(R.string.skill_guitar)
    SkillType.COOKING -> stringResource(R.string.skill_cooking)
    SkillType.MARTIAL_ARTS -> stringResource(R.string.skill_martial_arts)
    SkillType.PROGRAMMING -> stringResource(R.string.skill_programming)
    SkillType.WRITING -> stringResource(R.string.skill_writing)
}

@Composable
private fun sideHustleTitle(type: HustleType): String = when (type) {
    HustleType.RIDE_SHARE -> stringResource(R.string.hustle_ride_share_title)
    HustleType.FREELANCE_CODING -> stringResource(R.string.hustle_freelance_coding_title)
    HustleType.TUTORING -> stringResource(R.string.hustle_tutoring_title)
    HustleType.FOOD_DELIVERY -> stringResource(R.string.hustle_food_delivery_title)
    HustleType.RESELLING -> stringResource(R.string.hustle_reselling_title)
    HustleType.HANDMADE_CRAFTS -> stringResource(R.string.hustle_handmade_crafts_title)
    HustleType.STREAMING -> stringResource(R.string.hustle_streaming_title)
    HustleType.SCRIPT_CODING -> stringResource(R.string.hustle_script_coding_title)
}

@Composable
private fun sideHustleDescription(type: HustleType): String = when (type) {
    HustleType.RIDE_SHARE -> stringResource(R.string.hustle_ride_share_desc)
    HustleType.FREELANCE_CODING -> stringResource(R.string.hustle_freelance_coding_desc)
    HustleType.TUTORING -> stringResource(R.string.hustle_tutoring_desc)
    HustleType.FOOD_DELIVERY -> stringResource(R.string.hustle_food_delivery_desc)
    HustleType.RESELLING -> stringResource(R.string.hustle_reselling_desc)
    HustleType.HANDMADE_CRAFTS -> stringResource(R.string.hustle_handmade_crafts_desc)
    HustleType.STREAMING -> stringResource(R.string.hustle_streaming_desc)
    HustleType.SCRIPT_CODING -> stringResource(R.string.hustle_script_coding_desc)
}

@Composable
private fun sideHustleRequirementLabel(type: HustleType): String = when (type) {
    HustleType.RIDE_SHARE -> stringResource(R.string.hustle_ride_share_req)
    HustleType.FREELANCE_CODING -> stringResource(R.string.hustle_freelance_coding_req)
    HustleType.TUTORING -> stringResource(R.string.hustle_tutoring_req)
    HustleType.RESELLING -> stringResource(R.string.hustle_reselling_req)
    HustleType.FOOD_DELIVERY -> stringResource(R.string.msg_side_hustle_prerequisites)
    HustleType.HANDMADE_CRAFTS -> stringResource(R.string.hustle_handmade_crafts_req)
    HustleType.STREAMING -> stringResource(R.string.hustle_streaming_req)
    HustleType.SCRIPT_CODING -> stringResource(R.string.hustle_script_coding_req)
}
