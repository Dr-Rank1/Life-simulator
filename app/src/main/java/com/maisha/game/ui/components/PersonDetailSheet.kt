// app/src/main/java/com/maisha/game/ui/components/PersonDetailSheet.kt
package com.maisha.game.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.MilestoneKind
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.RelationshipMilestone
import com.maisha.game.data.model.RelationshipStage
import com.maisha.game.data.model.SocialBondType
import com.maisha.game.data.model.relationshipTierFor
import com.maisha.game.domain.GiftTier
import com.maisha.game.domain.InteractionType
import com.maisha.game.domain.RelationshipEngine
import com.maisha.game.ui.avatar.ProceduralAvatarPortrait
import com.maisha.game.ui.kit.BannerSeverity
import com.maisha.game.ui.kit.DeltaChip
import com.maisha.game.ui.kit.EmptyState
import com.maisha.game.ui.kit.InlineBanner
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SectionHeader
import com.maisha.game.ui.kit.SheetScaffoldContent
import com.maisha.game.ui.kit.StatBar
import com.maisha.game.ui.kit.StatOrbData
import com.maisha.game.ui.kit.StatOrbRow
import com.maisha.game.ui.kit.StatusPill
import kotlinx.collections.immutable.persistentListOf
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.icons.rounded.AutoFixHigh
import com.maisha.game.ui.theme.icons.rounded.Campaign
import com.maisha.game.ui.theme.icons.rounded.CardGiftcard
import com.maisha.game.ui.theme.icons.rounded.Celebration
import com.maisha.game.ui.theme.icons.rounded.ChevronRight
import com.maisha.game.ui.theme.icons.rounded.Coffee
import com.maisha.game.ui.theme.icons.rounded.Diamond
import com.maisha.game.ui.theme.icons.rounded.FlightTakeoff
import com.maisha.game.ui.theme.icons.rounded.Gavel
import com.maisha.game.ui.theme.icons.rounded.Handshake
import com.maisha.game.ui.theme.icons.rounded.HeartBroken
import com.maisha.game.ui.theme.icons.rounded.Lightbulb
import com.maisha.game.ui.theme.icons.rounded.Payments
import com.maisha.game.ui.theme.icons.rounded.RecordVoiceOver
import com.maisha.game.ui.theme.icons.rounded.School
import com.maisha.game.ui.theme.icons.rounded.SpeakerNotesOff
import com.maisha.game.ui.theme.icons.rounded.SportsEsports
import com.maisha.game.ui.theme.icons.rounded.Stroller
import com.maisha.game.util.formatMoney
import kotlin.math.roundToInt

/**
 * Full profile sheet for a person in the player's life.
 *
 * Renders inside [SheetScaffoldContent] with large mood-synced portrait, personality [TagChip]s,
 * Bond & Drama [StatBar]s, concise `"Last time: ..."` memory line, 3 most recent shared milestones
 * from [Person.milestones], per-person timeline chapters, and action tiles with Canvas cooldown
 * rings for yearly anti-farming limits.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonDetailSheet(
    member: Person,
    playerCountryCode: String,
    playerMoney: Int,
    playerAge: Int,
    isIncarcerated: Boolean = false,
    isMarried: Boolean,
    relationLabel: String,
    dateNightCost: Int = 0,
    childHospitalCost: Int = 0,
    divorceSettlementCost: Int = 0,
    onInteraction: (InteractionType, GiftTier?) -> Unit,
    onMakeExclusive: () -> Unit = {},
    onPropose: () -> Unit,
    onProposeWithPrenup: () -> Unit = onPropose,
    onBreakUp: () -> Unit,
    onHaveChild: () -> Unit,
    onReconcileRivalry: (String) -> Unit = {},
    onDismiss: () -> Unit = {}
) {
    val tokens = MaishaKitTheme.tokens
    val isSpouse = member.relation == RelationType.SPOUSE
    val isChild = member.relation == RelationType.CHILD
    val isGrandchild = member.relation == RelationType.GRANDCHILD
    val isEnemy = member.relation == RelationType.ENEMY
    val isMinorChild = RelationshipEngine.isMinorChild(member)
    val isAdultChild = RelationshipEngine.isAdultChild(member)
    val canAskForMoney = !isSpouse && !isChild && !isGrandchild
    val canSetUpDate = member.relation == RelationType.SIBLING ||
        member.relation == RelationType.FRIEND ||
        member.relation == RelationType.BEST_FRIEND

    var prevLevel by remember(member.id) { mutableIntStateOf(member.relationshipLevel) }
    var deltaBond by remember(member.id) { mutableIntStateOf(0) }
    var recentInteraction by remember(member.id) { mutableStateOf<InteractionType?>(null) }

    LaunchedEffect(member.relationshipLevel) {
        if (member.relationshipLevel != prevLevel) {
            deltaBond = member.relationshipLevel - prevLevel
            prevLevel = member.relationshipLevel
        }
    }

    val pendingGiftTier = rememberConfirmableAction<GiftTier>()
    val pendingTravel = rememberConfirmableAction<Unit>()
    val pendingAllowance = rememberConfirmableAction<Unit>()
    val pendingBreakUp = rememberConfirmableAction<Unit>()
    val pendingDivorce = rememberConfirmableAction<Unit>()
    val pendingHaveChild = rememberConfirmableAction<Unit>()
    val pendingDateNight = rememberConfirmableAction<Unit>()
    val pendingFinancialSupport = rememberConfirmableAction<Unit>()
    val pendingCelebrateMilestone = rememberConfirmableAction<Unit>()

    val travelCost = EconomyScaler.scaleRelationshipCost(
        RelationshipEngine.TRAVEL_BASE_COST_KENYA,
        playerCountryCode,
        playerAge
    )
    val allowanceCost = EconomyScaler.scaleAmount(
        RelationshipEngine.ALLOWANCE_BASE_COST_KENYA,
        playerCountryCode
    )
    val resolvedDateNightCost = if (dateNightCost > 0) {
        dateNightCost
    } else {
        EconomyScaler.scaleRelationshipCost(
            RelationshipEngine.DATE_NIGHT_COST_KENYA,
            playerCountryCode,
            playerAge
        )
    }
    val resolvedChildCost = if (childHospitalCost > 0) {
        childHospitalCost
    } else {
        EconomyScaler.scaleAmount(
            RelationshipEngine.CHILD_HOSPITAL_COST_KENYA,
            playerCountryCode
        )
    }
    val resolvedDivorceCost = if (divorceSettlementCost > 0) {
        divorceSettlementCost
    } else {
        val base = EconomyScaler.scaleAmount(
            RelationshipEngine.DIVORCE_SETTLEMENT_KENYA,
            playerCountryCode
        )
        if (member.prenupSigned) {
            (base * RelationshipEngine.PRENUP_SETTLEMENT_FRACTION).roundToInt()
        } else {
            base
        }
    }
    val financialSupportCost = EconomyScaler.scaleAmount(
        RelationshipEngine.FINANCIAL_SUPPORT_COST_KENYA,
        playerCountryCode
    )
    val celebrateMilestoneCost = EconomyScaler.scaleAmount(
        RelationshipEngine.CELEBRATE_MILESTONE_COST_KENYA,
        playerCountryCode
    )
    val tier = relationshipTierFor(member.relationshipLevel)
    val roleTone = if (member.alive) relationSemanticTone(member.relation) else Tone.MUTED
    val roleColors = tokens.resolve(roleTone)

    val liveExpression = remember(member.relationshipLevel, member.crazy, member.alive) {
        when {
            !member.alive -> Expression.NEUTRAL
            member.relationshipLevel < 25 -> Expression.ANGRY
            member.relationshipLevel < 45 -> Expression.SAD
            member.relationshipLevel >= 75 -> Expression.HAPPY
            member.crazy >= 70 -> Expression.SURPRISED
            else -> Expression.NEUTRAL
        }
    }
    val travelEnabled = member.alive && RelationshipEngine.canTravelTogether(member) && !isIncarcerated

    fun giftCost(tier: GiftTier) = EconomyScaler.scaleRelationshipCost(
        tier.baseCostKenya,
        playerCountryCode,
        playerAge
    )

    fun handleInteraction(type: InteractionType, tier: GiftTier? = null) {
        recentInteraction = type
        onInteraction(type, tier)
    }

    ConfirmableActionHost(
        state = pendingGiftTier,
        onConfirmed = { giftTier -> handleInteraction(InteractionType.GIFT, giftTier) }
    ) { giftTier, onConfirm, onDismissDialog ->
        ConfirmActionDialog(
            title = stringResource(R.string.confirm_gift_title),
            description = stringResource(
                R.string.confirm_cost_body,
                formatMoney(giftCost(giftTier), playerCountryCode)
            ),
            confirmLabel = stringResource(R.string.btn_confirm),
            severity = ConfirmSeverity.NEUTRAL,
            onConfirm = onConfirm,
            onDismiss = onDismissDialog
        )
    }

    ConfirmableActionHost(
        state = pendingTravel,
        onConfirmed = { handleInteraction(InteractionType.TRAVEL_TOGETHER, null) }
    ) { _, onConfirm, onDismissDialog ->
        ConfirmActionDialog(
            title = stringResource(R.string.confirm_travel_title),
            description = stringResource(
                R.string.confirm_cost_body,
                formatMoney(travelCost, playerCountryCode)
            ),
            confirmLabel = stringResource(R.string.btn_confirm),
            severity = ConfirmSeverity.NEUTRAL,
            onConfirm = onConfirm,
            onDismiss = onDismissDialog
        )
    }

    ConfirmableActionHost(
        state = pendingAllowance,
        onConfirmed = { handleInteraction(InteractionType.PAY_ALLOWANCE, null) }
    ) { _, onConfirm, onDismissDialog ->
        ConfirmActionDialog(
            title = stringResource(R.string.confirm_allowance_title),
            description = stringResource(
                R.string.confirm_allowance_body,
                member.name,
                formatMoney(allowanceCost, playerCountryCode)
            ),
            confirmLabel = stringResource(R.string.btn_confirm),
            severity = ConfirmSeverity.NEUTRAL,
            onConfirm = onConfirm,
            onDismiss = onDismissDialog
        )
    }

    ConfirmableActionHost(
        state = pendingDateNight,
        onConfirmed = { handleInteraction(InteractionType.DATE_NIGHT, null) }
    ) { _, onConfirm, onDismissDialog ->
        ConfirmActionDialog(
            title = stringResource(R.string.btn_date_night),
            description = stringResource(
                R.string.confirm_cost_body,
                formatMoney(resolvedDateNightCost, playerCountryCode)
            ),
            confirmLabel = stringResource(R.string.btn_confirm),
            severity = ConfirmSeverity.NEUTRAL,
            onConfirm = onConfirm,
            onDismiss = onDismissDialog
        )
    }

    ConfirmableActionHost(
        state = pendingHaveChild,
        onConfirmed = { onHaveChild() }
    ) { _, onConfirm, onDismissDialog ->
        ConfirmActionDialog(
            title = stringResource(R.string.confirm_have_child_title),
            description = stringResource(
                R.string.confirm_have_child_body,
                formatMoney(resolvedChildCost, playerCountryCode)
            ),
            confirmLabel = stringResource(R.string.btn_have_child),
            severity = ConfirmSeverity.NEUTRAL,
            onConfirm = onConfirm,
            onDismiss = onDismissDialog
        )
    }

    ConfirmableActionHost(
        state = pendingCelebrateMilestone,
        onConfirmed = { handleInteraction(InteractionType.CELEBRATE_MILESTONE, null) }
    ) { _, onConfirm, onDismissDialog ->
        ConfirmActionDialog(
            title = stringResource(R.string.btn_celebrate_milestone, formatMoney(celebrateMilestoneCost, playerCountryCode)),
            description = stringResource(
                R.string.confirm_cost_body,
                formatMoney(celebrateMilestoneCost, playerCountryCode)
            ),
            confirmLabel = stringResource(R.string.btn_confirm),
            severity = ConfirmSeverity.NEUTRAL,
            onConfirm = onConfirm,
            onDismiss = onDismissDialog
        )
    }

    ConfirmableActionHost(
        state = pendingFinancialSupport,
        onConfirmed = { handleInteraction(InteractionType.FINANCIAL_SUPPORT, null) }
    ) { _, onConfirm, onDismissDialog ->
        ConfirmActionDialog(
            title = stringResource(
                R.string.btn_financial_support,
                formatMoney(financialSupportCost, playerCountryCode)
            ),
            description = stringResource(
                R.string.confirm_cost_body,
                formatMoney(financialSupportCost, playerCountryCode)
            ),
            confirmLabel = stringResource(R.string.btn_confirm),
            severity = ConfirmSeverity.NEUTRAL,
            onConfirm = onConfirm,
            onDismiss = onDismissDialog
        )
    }

    ConfirmableActionHost(
        state = pendingBreakUp,
        onConfirmed = { onBreakUp() }
    ) { _, onConfirm, onDismissDialog ->
        ConfirmActionDialog(
            title = stringResource(R.string.confirm_break_up_title),
            description = stringResource(R.string.confirm_break_up_body, member.name),
            confirmLabel = stringResource(R.string.btn_break_up),
            severity = ConfirmSeverity.WARNING,
            onConfirm = onConfirm,
            onDismiss = onDismissDialog
        )
    }

    ConfirmableActionHost(
        state = pendingDivorce,
        onConfirmed = { onBreakUp() }
    ) { _, onConfirm, onDismissDialog ->
        ConfirmActionDialog(
            title = stringResource(R.string.confirm_divorce_title),
            description = stringResource(
                R.string.confirm_divorce_body,
                member.name,
                formatMoney(resolvedDivorceCost, playerCountryCode)
            ),
            confirmLabel = stringResource(R.string.btn_divorce, formatMoney(resolvedDivorceCost, playerCountryCode)),
            severity = ConfirmSeverity.WARNING,
            onConfirm = onConfirm,
            onDismiss = onDismissDialog
        )
    }

    val ageAndRoleSubtitle = if (member.occupation.isNotBlank() && member.occupation != "Unemployed") {
        "${stringResource(R.string.format_age, member.age)} · $relationLabel · ${member.occupation}"
    } else {
        "${stringResource(R.string.format_age, member.age)} · $relationLabel"
    }

    val personalityTags = personalityTagSpecs(member)
    val recentMemoryLine = recentMemorySummaryLine(member, recentInteraction)
    val topMemories = remember(member.milestones) { recentSharedMilestones(member, limit = 3) }
    val earlierMemoryCount = (member.milestones.size - topMemories.size).coerceAtLeast(0)
    val (timelineHeadline, timelineChapters) = buildPersonTimelineChapters(member, playerAge)

    val sheetContext = if (roleTone == Tone.DANGER || member.relation == RelationType.SPOUSE) {
        com.maisha.game.ui.theme.MaishaContext.ROMANCE
    } else {
        com.maisha.game.ui.theme.MaishaContext.FAMILY
    }

    SheetScaffoldContent(
        title = member.name,
        subtitle = ageAndRoleSubtitle,
        leadingIcon = AppIcons.forRelationType(member.relation),
        tone = roleTone,
        context = sheetContext,
        onDismiss = onDismiss
    ) {
        // 1. Profile Hero Card
        LedgeCard(
            variant = LedgeCardVariant.TINTED,
            tone = roleTone,
            hasLedge = true,
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DualRingBondAvatarFrame(
                        bondLevel = member.relationshipLevel,
                        roleTone = roleTone,
                        mood = liveExpression,
                        size = 90.dp,
                        ringWidth = 3.dp,
                        alpha = if (member.alive) 1f else 0.62f
                    ) {
                        ProceduralAvatarPortrait(
                            config = member.avatarConfig,
                            age = member.age,
                            expression = liveExpression,
                            useCachedBitmap = false
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (member.secondaryCountryCode != null) {
                                HeritageCountryFlags(
                                    primaryCountryCode = member.countryCode,
                                    secondaryCountryCode = member.secondaryCountryCode,
                                    size = 16.dp
                                )
                            } else if (member.countryCode != playerCountryCode) {
                                CountryFlag(countryCode = member.countryCode, size = 16.dp)
                            }
                            StatusPill(
                                label = relationshipTierLabel(tier),
                                tone = when (member.relationshipLevel) {
                                    in 70..100 -> Tone.POSITIVE
                                    in 35..69 -> Tone.WARM
                                    else -> Tone.DANGER
                                }
                            )
                            DramaFlameGauge(
                                drama = member.crazy,
                                size = 18.dp
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!member.alive) {
                                StatusPill(
                                    label = stringResource(R.string.person_deceased_badge),
                                    tone = Tone.MUTED,
                                    leadingIcon = AppIcons.PastMarker
                                )
                            }
                            if (isSpouse && !member.isMarried) {
                                val stageLabel = when (member.stage) {
                                    RelationshipStage.CASUAL -> stringResource(R.string.stage_casual)
                                    RelationshipStage.EXCLUSIVE -> stringResource(R.string.stage_exclusive)
                                    RelationshipStage.ENGAGED -> stringResource(R.string.stage_engaged)
                                    RelationshipStage.MARRIED -> stringResource(R.string.stage_married)
                                }
                                StatusPill(label = stageLabel, tone = Tone.BRAND)
                            }
                            if (isSpouse && member.isMarried) {
                                StatusPill(
                                    label = if (member.prenupSigned) {
                                        stringResource(R.string.badge_prenup_signed)
                                    } else {
                                        stringResource(R.string.badge_prenup_none)
                                    },
                                    tone = if (member.prenupSigned) Tone.INFO else Tone.WARNING
                                )
                            }
                        }
                    }
                }

                // Personality & Trait Sticker Chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    personalityTags.forEachIndexed { idx, spec ->
                        StickerPersonalityTag(
                            label = spec.label,
                            tone = spec.tone,
                            leadingIcon = spec.icon,
                            tiltDegrees = if (idx % 2 == 0) -1.6f else 1.5f
                        )
                    }
                    member.traits.distinctBy { it.uppercase() }.forEachIndexed { idx, traitId ->
                        StickerPersonalityTag(
                            label = TraitUiHelper.traitDisplayName(traitId),
                            tone = TraitUiHelper.traitTone(traitId),
                            leadingIcon = TraitUiHelper.traitIcon(traitId),
                            tiltDegrees = if ((idx + personalityTags.size) % 2 == 0) -1.4f else 1.6f
                        )
                    }
                }

                // Dual Bond & Drama Enamel Glass StatOrbs
                StatOrbRow(
                    items = persistentListOf(
                        StatOrbData(
                            id = "person_bond_${member.id}",
                            label = stringResource(R.string.stat_relationship),
                            value = member.relationshipLevel,
                            icon = AppIcons.Relationship,
                            delta = deltaBond
                        ),
                        StatOrbData(
                            id = "person_temperament_${member.id}",
                            label = stringResource(R.string.stat_temperament),
                            value = member.crazy,
                            icon = AppIcons.UnderworldHeat,
                            invertPolarity = true
                        )
                    ),
                    orbSize = 54.dp
                )

                // Concise One-Line Memory Line ("Last time: ...") + Live Quote
                val reactiveThought = when (recentInteraction) {
                    InteractionType.COMPLIMENT -> stringResource(R.string.npc_thought_compliment)
                    InteractionType.GIFT -> stringResource(R.string.npc_thought_gift)
                    InteractionType.ARGUE -> stringResource(R.string.npc_thought_argue)
                    InteractionType.PRANK -> stringResource(R.string.npc_thought_prank)
                    InteractionType.ASK_FOR_MONEY -> stringResource(R.string.npc_thought_money)
                    InteractionType.SPEND_TIME -> stringResource(R.string.npc_thought_time)
                    else -> when {
                        member.relationshipLevel >= 80 -> stringResource(R.string.npc_dialogue_high_bond)
                        member.relationshipLevel >= 55 -> stringResource(R.string.npc_dialogue_warm)
                        member.relationshipLevel >= 35 -> stringResource(R.string.npc_dialogue_neutral)
                        member.relationshipLevel >= 15 -> stringResource(R.string.npc_dialogue_cool)
                        else -> stringResource(R.string.npc_dialogue_hostile)
                    }
                }

                LedgeCard(
                    variant = LedgeCardVariant.SUNKEN,
                    tone = Tone.NEUTRAL,
                    hasLedge = false,
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = recentMemoryLine,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.inkPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            AnimatedVisibility(
                                visible = deltaBond != 0,
                                enter = fadeIn() + slideInVertically(),
                                exit = fadeOut()
                            ) {
                                DeltaChip(delta = deltaBond)
                            }
                        }
                        Text(
                            text = reactiveThought,
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = tokens.inkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (member.socialBond != SocialBondType.NONE) {
                    val (bondTone, bondLabel, bondDesc) = when (member.socialBond) {
                        SocialBondType.RECURRING_RIVAL -> Triple(
                            Tone.WARNING,
                            stringResource(R.string.badge_rival),
                            stringResource(R.string.reactive_rival_desc)
                        )
                        SocialBondType.BENEFACTOR_MENTOR -> Triple(
                            Tone.INFO,
                            stringResource(R.string.badge_benefactor),
                            stringResource(R.string.reactive_benefactor_desc)
                        )
                        SocialBondType.FAMILY_FEUD -> Triple(
                            Tone.DANGER,
                            stringResource(R.string.badge_feud),
                            stringResource(R.string.reactive_feud_desc, member.feudFamilyName ?: "Rival", 65)
                        )
                        SocialBondType.FAMILY_ALLY -> Triple(
                            Tone.POSITIVE,
                            stringResource(R.string.badge_ally),
                            stringResource(R.string.reactive_ally_desc, member.feudFamilyName ?: "Allied", 75)
                        )
                        SocialBondType.NONE -> Triple(Tone.NEUTRAL, "", "")
                    }
                    InlineBanner(
                        title = bondLabel,
                        message = bondDesc,
                        severity = when (bondTone) {
                            Tone.DANGER -> BannerSeverity.ERROR
                            Tone.WARNING -> BannerSeverity.WARNING
                            Tone.POSITIVE -> BannerSeverity.SUCCESS
                            else -> BannerSeverity.INFO
                        }
                    )
                }
            }
        }

        if (!member.alive) {
            InlineBanner(
                message = stringResource(R.string.person_deceased_notice),
                severity = BannerSeverity.INFO
            )
        }

        // 2. NPC Memory: Three Most Recent Shared Milestones (Read-Only)
        SectionHeader(
            title = stringResource(R.string.person_recent_memories_title),
            subtitle = if (earlierMemoryCount > 0) {
                stringResource(R.string.person_memories_earlier, earlierMemoryCount)
            } else null,
            icon = AppIcons.Gift,
            tone = Tone.BRAND
        )

        if (topMemories.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.person_recent_memories_title),
                body = stringResource(R.string.empty_person_memories),
                icon = AppIcons.Relationship,
                tone = Tone.NEUTRAL
            )
        } else {
            LedgeCard(
                variant = LedgeCardVariant.FLAT,
                tone = Tone.NEUTRAL,
                hasLedge = false,
                contentPadding = PaddingValues(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    topMemories.forEach { milestone ->
                        RecentMilestoneCardRow(milestone = milestone)
                    }
                }
            }
        }

        // 3. Per-Person Timeline View ("Met at 14, first date at 19")
        SectionHeader(
            title = stringResource(R.string.person_timeline_title),
            subtitle = timelineHeadline,
            icon = AppIcons.Timeline,
            tone = Tone.INFO
        )

        LedgeCard(
            variant = LedgeCardVariant.SUNKEN,
            tone = Tone.INFO,
            hasLedge = false,
            contentPadding = PaddingValues(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                timelineChapters.forEachIndexed { idx, entry ->
                    PersonTimelineChapterRow(
                        entry = entry,
                        isLast = idx == timelineChapters.lastIndex
                    )
                }
            }
        }

        // 4. Relationship Actions with Cooldown Rings
        if (member.alive) {
            if (isAdultChild) {
                SectionHeader(
                    title = stringResource(R.string.section_adult_child_actions),
                    icon = AppIcons.Family,
                    tone = Tone.POSITIVE
                )
                val visitDone = member.interactedTypesThisYear.contains(InteractionType.SPEND_TIME.name)
                val discussDone = member.interactedTypesThisYear.contains(InteractionType.DISCUSS_LIFE_CHOICES.name)

                InteractionGridRow(
                    tile1 = {
                        InteractionTile(
                            title = stringResource(R.string.tile_visit),
                            icon = Icons.Rounded.Coffee,
                            tone = Tone.INFO,
                            isUsedThisYear = visitDone,
                            onClick = { handleInteraction(InteractionType.SPEND_TIME, null) }
                        )
                    },
                    tile2 = {
                        InteractionTile(
                            title = stringResource(R.string.tile_discuss_life),
                            icon = Icons.Rounded.Lightbulb,
                            tone = Tone.WARM,
                            isUsedThisYear = discussDone,
                            onClick = { handleInteraction(InteractionType.DISCUSS_LIFE_CHOICES, null) }
                        )
                    }
                )

                InteractionGridRow(
                    tile1 = {
                        InteractionTile(
                            title = stringResource(R.string.tile_financial_support),
                            icon = Icons.Rounded.Payments,
                            tone = Tone.POSITIVE,
                            costLabel = formatMoney(financialSupportCost, playerCountryCode),
                            enabled = playerMoney >= financialSupportCost,
                            onClick = { pendingFinancialSupport.request(Unit) }
                        )
                    },
                    tile2 = {
                        InteractionTile(
                            title = stringResource(R.string.tile_celebrate),
                            icon = Icons.Rounded.Celebration,
                            tone = Tone.BRAND,
                            costLabel = formatMoney(celebrateMilestoneCost, playerCountryCode),
                            enabled = playerMoney >= celebrateMilestoneCost,
                            onClick = { pendingCelebrateMilestone.request(Unit) }
                        )
                    }
                )
            }

            if (isMinorChild) {
                SectionHeader(
                    title = stringResource(R.string.section_parenting_actions),
                    icon = AppIcons.Childhood,
                    tone = Tone.POSITIVE
                )
                val playDone = member.interactedTypesThisYear.contains(InteractionType.SPEND_TIME.name)
                val hwDone = member.interactedTypesThisYear.contains(InteractionType.HELP_WITH_HOMEWORK.name)

                InteractionGridRow(
                    tile1 = {
                        InteractionTile(
                            title = stringResource(R.string.tile_play_together),
                            icon = Icons.Rounded.SportsEsports,
                            tone = Tone.POSITIVE,
                            isUsedThisYear = playDone,
                            onClick = { handleInteraction(InteractionType.SPEND_TIME, null) }
                        )
                    },
                    tile2 = {
                        InteractionTile(
                            title = stringResource(R.string.tile_help_homework),
                            icon = Icons.Rounded.School,
                            tone = Tone.INFO,
                            isUsedThisYear = hwDone,
                            onClick = { handleInteraction(InteractionType.HELP_WITH_HOMEWORK, null) }
                        )
                    }
                )

                InteractionGridRow(
                    tile1 = {
                        InteractionTile(
                            title = stringResource(R.string.tile_allowance),
                            icon = Icons.Rounded.Payments,
                            tone = Tone.WARM,
                            costLabel = formatMoney(allowanceCost, playerCountryCode),
                            enabled = playerMoney >= allowanceCost,
                            onClick = { pendingAllowance.request(Unit) }
                        )
                    },
                    tile2 = {
                        InteractionTile(
                            title = stringResource(R.string.tile_discipline),
                            icon = Icons.Rounded.Gavel,
                            tone = Tone.DANGER,
                            onClick = { handleInteraction(InteractionType.DISCIPLINE, null) }
                        )
                    }
                )

                InteractionGridRow(
                    tile1 = {
                        val giftSmallCost = giftCost(GiftTier.SMALL)
                        InteractionTile(
                            title = stringResource(R.string.btn_gift_small),
                            icon = Icons.Rounded.CardGiftcard,
                            tone = Tone.BRAND,
                            costLabel = formatMoney(giftSmallCost, playerCountryCode),
                            enabled = playerMoney >= giftSmallCost,
                            onClick = { pendingGiftTier.request(GiftTier.SMALL) }
                        )
                    },
                    tile2 = {
                        val giftMedCost = giftCost(GiftTier.MEDIUM)
                        InteractionTile(
                            title = stringResource(R.string.btn_gift_medium),
                            icon = Icons.Rounded.CardGiftcard,
                            tone = Tone.BRAND,
                            costLabel = formatMoney(giftMedCost, playerCountryCode),
                            enabled = playerMoney >= giftMedCost,
                            onClick = { pendingGiftTier.request(GiftTier.MEDIUM) }
                        )
                    }
                )
            } else if (playerAge < 3) {
                SectionHeader(
                    title = stringResource(R.string.section_bond_actions),
                    icon = AppIcons.Childhood,
                    tone = Tone.BRAND
                )
                val cuddleDone = member.interactedTypesThisYear.contains(InteractionType.SPEND_TIME.name)
                val babbleDone = member.interactedTypesThisYear.contains(InteractionType.COMPLIMENT.name)
                val tantrumDone = member.interactedTypesThisYear.contains(InteractionType.ARGUE.name)

                InteractionGridRow(
                    tile1 = {
                        InteractionTile(
                            title = stringResource(R.string.tile_cuddle),
                            icon = Icons.Rounded.Favorite,
                            tone = Tone.BRAND,
                            isUsedThisYear = cuddleDone,
                            onClick = { handleInteraction(InteractionType.SPEND_TIME, null) }
                        )
                    },
                    tile2 = {
                        InteractionTile(
                            title = stringResource(R.string.tile_babble),
                            icon = Icons.Rounded.RecordVoiceOver,
                            tone = Tone.WARM,
                            isUsedThisYear = babbleDone,
                            onClick = { handleInteraction(InteractionType.COMPLIMENT, null) }
                        )
                    }
                )

                InteractionGridRow(
                    tile1 = {
                        InteractionTile(
                            title = stringResource(R.string.tile_tantrum),
                            icon = Icons.Rounded.Campaign,
                            tone = Tone.DANGER,
                            isUsedThisYear = tantrumDone,
                            onClick = { handleInteraction(InteractionType.ARGUE, null) }
                        )
                    }
                )
            } else if (playerAge in 3..5) {
                SectionHeader(
                    title = stringResource(R.string.section_bond_actions),
                    icon = AppIcons.Childhood,
                    tone = Tone.BRAND
                )
                val playDone = member.interactedTypesThisYear.contains(InteractionType.SPEND_TIME.name)
                val compDone = member.interactedTypesThisYear.contains(InteractionType.COMPLIMENT.name)
                val tantrumDone = member.interactedTypesThisYear.contains(InteractionType.ARGUE.name)

                InteractionGridRow(
                    tile1 = {
                        InteractionTile(
                            title = stringResource(R.string.tile_play_together),
                            icon = Icons.Rounded.SportsEsports,
                            tone = Tone.POSITIVE,
                            isUsedThisYear = playDone,
                            onClick = { handleInteraction(InteractionType.SPEND_TIME, null) }
                        )
                    },
                    tile2 = {
                        InteractionTile(
                            title = stringResource(R.string.tile_compliment),
                            icon = Icons.Rounded.Favorite,
                            tone = Tone.BRAND,
                            isUsedThisYear = compDone,
                            onClick = { handleInteraction(InteractionType.COMPLIMENT, null) }
                        )
                    }
                )

                InteractionGridRow(
                    tile1 = {
                        InteractionTile(
                            title = stringResource(R.string.tile_tantrum),
                            icon = Icons.Rounded.Campaign,
                            tone = Tone.DANGER,
                            isUsedThisYear = tantrumDone,
                            onClick = { handleInteraction(InteractionType.ARGUE, null) }
                        )
                    }
                )
            } else {
                SectionHeader(
                    title = stringResource(R.string.section_bond_actions),
                    icon = AppIcons.Relationship,
                    tone = Tone.BRAND
                )
                val spendTimeDone = member.interactedTypesThisYear.contains(InteractionType.SPEND_TIME.name)
                val compDone = member.interactedTypesThisYear.contains(InteractionType.COMPLIMENT.name)
                val adviceDone = member.interactedTypesThisYear.contains(InteractionType.ASK_FOR_ADVICE.name)
                val moneyDone = member.interactedTypesThisYear.contains(InteractionType.ASK_FOR_MONEY.name)
                val moneyUnlocked = member.relationshipLevel > 60

                InteractionGridRow(
                    tile1 = {
                        val playTogether = isChild || (isGrandchild && member.age < 12)
                        InteractionTile(
                            title = if (playTogether) stringResource(R.string.tile_play_together) else stringResource(R.string.tile_spend_time),
                            icon = if (playTogether) Icons.Rounded.SportsEsports else Icons.Rounded.Coffee,
                            tone = Tone.INFO,
                            isUsedThisYear = spendTimeDone,
                            onClick = { handleInteraction(InteractionType.SPEND_TIME, null) }
                        )
                    },
                    tile2 = {
                        InteractionTile(
                            title = stringResource(R.string.tile_compliment),
                            icon = Icons.Rounded.Favorite,
                            tone = Tone.BRAND,
                            isUsedThisYear = compDone,
                            onClick = { handleInteraction(InteractionType.COMPLIMENT, null) }
                        )
                    }
                )

                InteractionGridRow(
                    tile1 = {
                        InteractionTile(
                            title = stringResource(R.string.tile_ask_advice),
                            icon = Icons.Rounded.Lightbulb,
                            tone = Tone.WARM,
                            isUsedThisYear = adviceDone,
                            onClick = { handleInteraction(InteractionType.ASK_FOR_ADVICE, null) }
                        )
                    },
                    tile2 = if (canAskForMoney) {
                        {
                            InteractionTile(
                                title = stringResource(R.string.tile_ask_money),
                                icon = Icons.Rounded.Payments,
                                tone = Tone.POSITIVE,
                                isUsedThisYear = moneyDone,
                                enabled = moneyUnlocked && !moneyDone,
                                costLabel = if (!moneyUnlocked) stringResource(R.string.btn_ask_for_money_locked) else null,
                                onClick = { handleInteraction(InteractionType.ASK_FOR_MONEY, null) }
                            )
                        }
                    } else null
                )

                if (playerAge >= 16) {
                    SectionHeader(
                        title = stringResource(R.string.section_spend_actions),
                        icon = AppIcons.Gift,
                        tone = Tone.WARM
                    )
                    val giftSmallCost = giftCost(GiftTier.SMALL)
                    val giftMedCost = giftCost(GiftTier.MEDIUM)
                    val giftLargeCost = giftCost(GiftTier.LARGE)

                    InteractionGridRow(
                        tile1 = {
                            InteractionTile(
                                title = stringResource(R.string.btn_gift_small),
                                icon = Icons.Rounded.CardGiftcard,
                                tone = Tone.BRAND,
                                costLabel = formatMoney(giftSmallCost, playerCountryCode),
                                enabled = playerMoney >= giftSmallCost,
                                onClick = { pendingGiftTier.request(GiftTier.SMALL) }
                            )
                        },
                        tile2 = {
                            InteractionTile(
                                title = stringResource(R.string.btn_gift_medium),
                                icon = Icons.Rounded.CardGiftcard,
                                tone = Tone.BRAND,
                                costLabel = formatMoney(giftMedCost, playerCountryCode),
                                enabled = playerMoney >= giftMedCost,
                                onClick = { pendingGiftTier.request(GiftTier.MEDIUM) }
                            )
                        }
                    )

                    InteractionGridRow(
                        tile1 = {
                            InteractionTile(
                                title = stringResource(R.string.btn_gift_large),
                                icon = Icons.Rounded.Diamond,
                                tone = Tone.WARM,
                                costLabel = formatMoney(giftLargeCost, playerCountryCode),
                                enabled = playerMoney >= giftLargeCost,
                                onClick = { pendingGiftTier.request(GiftTier.LARGE) }
                            )
                        },
                        tile2 = {
                            InteractionTile(
                                title = stringResource(R.string.tile_vacation),
                                icon = Icons.Rounded.FlightTakeoff,
                                tone = Tone.INFO,
                                costLabel = formatMoney(travelCost, playerCountryCode),
                                enabled = travelEnabled && playerMoney >= travelCost,
                                onClick = { pendingTravel.request(Unit) }
                            )
                        }
                    )
                }

                if (member.relation == RelationType.SIBLING && playerAge >= 3) {
                    SectionHeader(
                        title = stringResource(R.string.section_fun_risk_actions),
                        icon = AppIcons.Prank,
                        tone = Tone.WARNING
                    )
                    val teamUpDone = member.interactedTypesThisYear.contains(InteractionType.SIBLING_TEAM_UP.name)
                    val borrowDone = member.interactedTypesThisYear.contains(InteractionType.SIBLING_BORROW_ITEM.name)
                    val competeDone = member.interactedTypesThisYear.contains(InteractionType.SIBLING_COMPETE.name)

                    InteractionGridRow(
                        tile1 = {
                            InteractionTile(
                                title = stringResource(R.string.tile_sibling_team_up),
                                icon = Icons.Rounded.Handshake,
                                tone = Tone.POSITIVE,
                                isUsedThisYear = teamUpDone,
                                onClick = { handleInteraction(InteractionType.SIBLING_TEAM_UP, null) }
                            )
                        },
                        tile2 = if (playerAge >= 5) {
                            {
                                InteractionTile(
                                    title = stringResource(R.string.tile_sibling_borrow),
                                    icon = Icons.Rounded.CardGiftcard,
                                    tone = Tone.WARM,
                                    isUsedThisYear = borrowDone,
                                    onClick = { handleInteraction(InteractionType.SIBLING_BORROW_ITEM, null) }
                                )
                            }
                        } else null
                    )

                    if (playerAge >= 5) {
                        InteractionGridRow(
                            tile1 = {
                                InteractionTile(
                                    title = stringResource(R.string.tile_sibling_compete),
                                    icon = Icons.Rounded.SportsEsports,
                                    tone = Tone.DANGER,
                                    isUsedThisYear = competeDone,
                                    onClick = { handleInteraction(InteractionType.SIBLING_COMPETE, null) }
                                )
                            }
                        )
                    }
                }

                val prankDone = member.interactedTypesThisYear.contains(InteractionType.PRANK.name)
                val dateDone = member.interactedTypesThisYear.contains(InteractionType.SET_UP_ON_DATE.name)
                val argueDone = member.interactedTypesThisYear.contains(InteractionType.ARGUE.name)
                val insultDone = member.interactedTypesThisYear.contains(InteractionType.INSULT.name)

                InteractionGridRow(
                    tile1 = {
                        InteractionTile(
                            title = stringResource(R.string.tile_prank),
                            icon = Icons.Rounded.AutoFixHigh,
                            tone = Tone.WARM,
                            isUsedThisYear = prankDone,
                            onClick = { handleInteraction(InteractionType.PRANK, null) }
                        )
                    },
                    tile2 = if (canSetUpDate && playerAge >= 16) {
                        {
                            InteractionTile(
                                title = stringResource(R.string.tile_set_up_date),
                                icon = Icons.Rounded.FavoriteBorder,
                                tone = Tone.BRAND,
                                isUsedThisYear = dateDone,
                                onClick = { handleInteraction(InteractionType.SET_UP_ON_DATE, null) }
                            )
                        }
                    } else null
                )

                InteractionGridRow(
                    tile1 = {
                        InteractionTile(
                            title = if (isChild) stringResource(R.string.btn_scold) else stringResource(R.string.tile_argue),
                            icon = Icons.Rounded.Campaign,
                            tone = Tone.DANGER,
                            isUsedThisYear = argueDone,
                            onClick = { handleInteraction(InteractionType.ARGUE, null) }
                        )
                    },
                    tile2 = {
                        InteractionTile(
                            title = stringResource(R.string.tile_insult),
                            icon = Icons.Rounded.SpeakerNotesOff,
                            tone = Tone.DANGER,
                            isUsedThisYear = insultDone,
                            onClick = { handleInteraction(InteractionType.INSULT, null) }
                        )
                    }
                )
            }

            if (isEnemy || member.socialBond == SocialBondType.RECURRING_RIVAL) {
                SectionHeader(
                    title = stringResource(R.string.section_rival_actions),
                    icon = AppIcons.Argue,
                    tone = Tone.WARNING
                )
                InteractionGridRow(
                    tile1 = {
                        InteractionTile(
                            title = stringResource(R.string.tile_reconcile),
                            icon = Icons.Rounded.Handshake,
                            tone = Tone.POSITIVE,
                            onClick = { onReconcileRivalry(member.id) }
                        )
                    }
                )
            }

            if (isSpouse) {
                SectionHeader(
                    title = stringResource(R.string.section_life_together),
                    icon = AppIcons.HeirCrown,
                    tone = Tone.WARM
                )

                if (!member.isMarried) {
                    if (member.stage == RelationshipStage.CASUAL) {
                        InteractionGridRow(
                            tile1 = {
                                InteractionTile(
                                    title = stringResource(R.string.tile_make_exclusive),
                                    icon = Icons.Rounded.Favorite,
                                    tone = Tone.BRAND,
                                    enabled = member.relationshipLevel >= 40,
                                    onClick = onMakeExclusive
                                )
                            }
                        )
                    }

                    val proposeUnlocked = member.relationshipLevel >= RelationshipEngine.PROPOSAL_THRESHOLD
                    InteractionGridRow(
                        tile1 = {
                            InteractionTile(
                                title = stringResource(R.string.tile_propose),
                                icon = Icons.Rounded.Diamond,
                                tone = Tone.BRAND,
                                enabled = proposeUnlocked,
                                costLabel = if (!proposeUnlocked) {
                                    stringResource(R.string.btn_propose_locked, RelationshipEngine.PROPOSAL_THRESHOLD)
                                } else null,
                                onClick = onPropose
                            )
                        },
                        tile2 = {
                            InteractionTile(
                                title = stringResource(R.string.tile_propose_prenup),
                                icon = Icons.Rounded.Handshake,
                                tone = Tone.WARM,
                                enabled = proposeUnlocked,
                                costLabel = if (!proposeUnlocked) {
                                    stringResource(R.string.btn_propose_locked, RelationshipEngine.PROPOSAL_THRESHOLD)
                                } else null,
                                onClick = onProposeWithPrenup
                            )
                        }
                    )
                }

                if (isMarried && member.isMarried) {
                    InteractionGridRow(
                        tile1 = {
                            InteractionTile(
                                title = stringResource(R.string.tile_date_night),
                                icon = Icons.Rounded.Favorite,
                                tone = Tone.BRAND,
                                costLabel = formatMoney(resolvedDateNightCost, playerCountryCode),
                                enabled = playerMoney >= resolvedDateNightCost,
                                onClick = { pendingDateNight.request(Unit) }
                            )
                        },
                        tile2 = {
                            InteractionTile(
                                title = stringResource(R.string.tile_have_baby),
                                icon = Icons.Rounded.Stroller,
                                tone = Tone.POSITIVE,
                                costLabel = formatMoney(resolvedChildCost, playerCountryCode),
                                enabled = playerMoney >= resolvedChildCost,
                                onClick = { pendingHaveChild.request(Unit) }
                            )
                        }
                    )
                }

                InteractionGridRow(
                    tile1 = {
                        InteractionTile(
                            title = if (member.isMarried) stringResource(R.string.tile_divorce) else stringResource(R.string.tile_break_up),
                            icon = Icons.Rounded.HeartBroken,
                            tone = Tone.DANGER,
                            costLabel = if (member.isMarried) {
                                formatMoney(resolvedDivorceCost, playerCountryCode)
                            } else null,
                            onClick = {
                                if (member.isMarried) pendingDivorce.request(Unit)
                                else pendingBreakUp.request(Unit)
                            }
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun RecentMilestoneCardRow(milestone: RelationshipMilestone) {
    val tokens = MaishaKitTheme.tokens
    val kind = milestone.kind?.let { runCatching { MilestoneKind.valueOf(it) }.getOrNull() }
    val (tone, icon) = when (kind) {
        MilestoneKind.BIG_ARGUMENT, MilestoneKind.INSULTED, MilestoneKind.GRUDGE -> Tone.DANGER to AppIcons.Argue
        MilestoneKind.MARRIED, MilestoneKind.LEGACY_CONTINUED -> Tone.WARM to AppIcons.HeirCrown
        MilestoneKind.STARTED_DATING, MilestoneKind.SET_UP_ON_DATE -> Tone.BRAND to AppIcons.SetUpDate
        MilestoneKind.TRAVELED_TOGETHER -> Tone.INFO to AppIcons.Travel
        else -> Tone.POSITIVE to AppIcons.Gift
    }
    val toneColors = tokens.resolve(tone)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(toneColors.container)
                .border(1.dp, toneColors.border, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = toneColors.accent,
                modifier = Modifier.size(17.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = milestoneDescription(milestone),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = tokens.inkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        StatusPill(
            label = stringResource(R.string.format_age, milestone.ageAtEvent),
            tone = Tone.NEUTRAL
        )
    }
}

@Composable
private fun PersonTimelineChapterRow(
    entry: PersonTimelineEntry,
    isLast: Boolean
) {
    val tokens = MaishaKitTheme.tokens
    val toneColors = tokens.resolve(entry.tone)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(18.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(toneColors.accent)
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(20.dp)
                        .background(tokens.hairline)
                )
            }
        }
        Text(
            text = entry.summary,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.inkPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 4.dp)
        )
    }
}

/**
 * Circular vector cooldown indicator replacing plain `"Used"` labels on relationship tiles.
 * Renders via `drawWithCache` so list/sheet animations stay free of `DrawScope` allocations.
 */
@Composable
private fun CooldownRingIndicator(
    actionTitle: String,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val trackColor = tokens.hairline
    val arcColor = tokens.warning.accent
    val cd = stringResource(R.string.person_action_cooldown_cd, actionTitle)

    Box(
        modifier = modifier
            .size(24.dp)
            .semantics { contentDescription = cd }
            .drawWithCache {
                val strokePx = 2.5.dp.toPx()
                val inset = strokePx / 2f + 1f
                val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)
                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                val arcTopLeft = Offset(inset, inset)
                onDrawBehind {
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = stroke
                    )
                    drawArc(
                        color = arcColor,
                        startAngle = -90f,
                        sweepAngle = 265f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = stroke
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = AppIcons.CooldownRing,
            contentDescription = null,
            tint = arcColor,
            modifier = Modifier.size(12.dp)
        )
    }
}

@Composable
private fun InteractionGridRow(
    tile1: @Composable () -> Unit,
    tile2: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(modifier = Modifier.weight(1f)) {
            tile1()
        }
        if (tile2 != null) {
            Box(modifier = Modifier.weight(1f)) {
                tile2()
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun InteractionTile(
    title: String,
    icon: ImageVector,
    tone: Tone,
    costLabel: String? = null,
    isUsedThisYear: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val active = enabled && !isUsedThisYear
    val effectiveTone = when {
        isUsedThisYear -> Tone.MUTED
        !enabled -> Tone.MUTED
        else -> tone
    }
    val toneColors = tokens.resolve(effectiveTone)

    LedgeCard(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp),
        variant = if (active) LedgeCardVariant.TINTED else LedgeCardVariant.SUNKEN,
        tone = effectiveTone,
        hasLedge = active,
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
        onClick = onClick,
        enabled = active,
        contentDescription = if (isUsedThisYear) {
            "$title · ${stringResource(R.string.person_action_cooldown)}"
        } else {
            title
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(toneColors.container)
                    .border(BorderStroke(1.dp, toneColors.border), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) toneColors.accent else tokens.inkTertiary,
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (active) tokens.inkPrimary else tokens.inkTertiary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 15.sp
                )
                when {
                    isUsedThisYear -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        CooldownRingIndicator(
                            actionTitle = title,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.person_action_cooldown),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.warning.onContainer,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    !costLabel.isNullOrBlank() -> Text(
                        text = costLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = if (enabled) tokens.positive.onContainer else tokens.danger.onContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!isUsedThisYear) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = if (active) toneColors.accent else tokens.inkTertiary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun relationshipTierLabel(tier: com.maisha.game.data.model.RelationshipTier): String = when (tier) {
    com.maisha.game.data.model.RelationshipTier.ESTRANGED -> stringResource(R.string.tier_estranged)
    com.maisha.game.data.model.RelationshipTier.DISTANT -> stringResource(R.string.tier_distant)
    com.maisha.game.data.model.RelationshipTier.COOL -> stringResource(R.string.tier_cool)
    com.maisha.game.data.model.RelationshipTier.FRIENDLY -> stringResource(R.string.tier_friendly)
    com.maisha.game.data.model.RelationshipTier.CLOSE -> stringResource(R.string.tier_close)
    com.maisha.game.data.model.RelationshipTier.INSEPARABLE -> stringResource(R.string.tier_inseparable)
}

@Composable
private fun AppIcons.forRelationType(relation: RelationType): ImageVector = when (relation) {
    RelationType.SPOUSE -> SetUpDate
    RelationType.CHILD, RelationType.GRANDCHILD -> Childhood
    RelationType.ENEMY -> Argue
    else -> Family
}
