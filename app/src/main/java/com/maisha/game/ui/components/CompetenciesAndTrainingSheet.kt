package com.maisha.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.DefaultCareerGraphCatalog
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CompetencyLevelTier
import com.maisha.game.data.model.CompetencyType
import com.maisha.game.data.model.TrainingActionType
import com.maisha.game.domain.career.CareerGraphService
import com.maisha.game.domain.career.CompetencyEngine
import com.maisha.game.ui.kit.BannerSeverity
import com.maisha.game.ui.kit.InlineBanner
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaContext
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney

/**
 * Competencies & Training board (`Prompt 46`):
 * - Role Fit % + explicit gap chips (`Leadership 34, needed 55`)
 * - Career XP & industry tenure summary
 * - 12 competency bars with role requirement markers
 * - Energy/turn-limited Training Board with focus competency selector
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CompetenciesAndTrainingSheet(
    character: Character,
    onTrainCompetency: (TrainingActionType, CompetencyType?) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val scores = remember(character.career.competencies, character.career.competenciesSeeded, character.education, character.skills, character.traits) {
        CompetencyEngine.competencyMap(character)
    }
    val activeRole = remember(character.career.roleId) {
        character.career.roleId?.let(DefaultCareerGraphCatalog::roleById)
    }
    val fitReport = remember(scores, activeRole) {
        CompetencyEngine.computeRoleFit(character, activeRole, scores)
    }
    val roleTargets = remember(activeRole) {
        activeRole?.requiredCompetencies.orEmpty()
            .mapNotNull { (k, v) ->
                runCatching { CompetencyType.valueOf(k.uppercase()) }.getOrNull()?.to(v)
            }
            .toMap()
    }
    val nextRoleTargets = remember(character.career.roleId, character.career.currentJob) {
        val nextRoles = character.career.currentJob?.let { j ->
            CareerGraphService.snapshot(character.career, j).nextRoles
        }.orEmpty()
        nextRoles.flatMap { r ->
            r.requiredCompetencies.keys.mapNotNull { k ->
                runCatching { CompetencyType.valueOf(k.uppercase()) }.getOrNull()
            }
        }.toSet().ifEmpty { roleTargets.keys }
    }
    var selectedFocus by remember {
        mutableStateOf(fitReport.gaps.firstOrNull()?.type ?: CompetencyType.TECHNICAL)
    }

    val remainingTrainings = (CompetencyEngine.MAX_TRAININGS_PER_YEAR - character.career.trainingActionsUsedThisYear).coerceAtLeast(0)
    val activePathId = character.career.pathId
    val effXp = if (!activePathId.isNullOrBlank()) {
        CompetencyEngine.effectivePathXp(character.career, activePathId)
    } else {
        character.career.pathXp.values.sum()
    }

    SheetScaffold(
        title = stringResource(R.string.section_competencies_training),
        subtitle = stringResource(R.string.desc_competencies_training),
        leadingIcon = AppIcons.Performance,
        tone = Tone.BRAND,
        context = MaishaContext.CAREER,
        onDismiss = onDismiss
    ) {
        // Career XP & Role Fit summary
        LedgeCard(
            modifier = Modifier.fillMaxWidth(),
            variant = LedgeCardVariant.FLAT,
            tone = if (fitReport.fitScore >= 75) Tone.POSITIVE else Tone.BRAND,
            hasLedge = false,
            contentPadding = PaddingValues(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (activeRole != null) {
                        StatusPill(
                            label = stringResource(R.string.career_role_fit_fmt, fitReport.fitScore),
                            tone = when {
                                fitReport.fitScore >= 78 -> Tone.POSITIVE
                                fitReport.fitScore >= 55 -> Tone.WARM
                                else -> Tone.DANGER
                            }
                        )
                    }
                    StatusPill(
                        label = stringResource(R.string.career_xp_fmt, effXp, character.career.roleXp),
                        tone = Tone.INFO
                    )
                    StatusPill(
                        label = stringResource(
                            R.string.career_training_slots_fmt,
                            remainingTrainings,
                            CompetencyEngine.MAX_TRAININGS_PER_YEAR,
                            character.career.energyLevel
                        ),
                        tone = if (remainingTrainings > 0) Tone.POSITIVE else Tone.MUTED
                    )
                }

                if (fitReport.gaps.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.career_gaps_header),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        fitReport.gaps.take(4).forEach { gap ->
                            val labelName = stringResource(competencyLabelRes(gap.type))
                            TagChip(
                                label = stringResource(
                                    R.string.career_gap_item_fmt,
                                    labelName,
                                    gap.current,
                                    gap.required
                                ),
                                tone = Tone.WARNING,
                                selected = selectedFocus == gap.type,
                                onClick = { selectedFocus = gap.type }
                            )
                        }
                    }
                } else if (activeRole != null) {
                    InlineBanner(
                        message = stringResource(R.string.career_gaps_all_met),
                        severity = BannerSeverity.INFO
                    )
                }
            }
        }

        // Prompt 60 Visual Competency Skill Graph (edges + glowing next-role requirement outlines)
        CompetencySkillGraphCard(
            scores = scores,
            nextRoleRequired = nextRoleTargets,
            selectedFocus = selectedFocus,
            onSelectNode = { selectedFocus = it }
        )

        // 12 Competencies breakdown with requirement markers
        Text(
            text = stringResource(R.string.career_all_competencies_header),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.inkPrimary
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CompetencyType.entries.forEach { type ->
                val score = (scores[type] ?: 25).coerceIn(0, 100)
                val required = roleTargets[type]
                val tier = CompetencyEngine.levelTier(score)
                val tierLabel = stringResource(competencyTierRes(tier))
                val isFocused = selectedFocus == type
                val barTone = when {
                    required != null && score < required -> Tone.WARNING
                    required != null -> Tone.POSITIVE
                    else -> Tone.BRAND
                }
                val barAccent = tokens.resolve(barTone).accent
                LedgeCard(
                    modifier = Modifier.fillMaxWidth(),
                    variant = LedgeCardVariant.FLAT,
                    tone = if (isFocused) Tone.BRAND else Tone.NEUTRAL,
                    hasLedge = false,
                    onClick = { selectedFocus = type },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${stringResource(competencyLabelRes(type))} · $tierLabel",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                                color = tokens.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (required != null) "$score / $required" else "$score/100",
                                style = TabularFigures,
                                fontWeight = FontWeight.Bold,
                                color = barAccent
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(tokens.surfaceSunken)
                        ) {
                            val fillFraction = (score / 100f).coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fillFraction)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(barAccent)
                            )
                            if (required != null) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    val reqFraction = (required / 100f).coerceIn(0.02f, 0.98f)
                                    Spacer(modifier = Modifier.weight(reqFraction))
                                    Box(
                                        modifier = Modifier
                                            .width(2.5.dp)
                                            .fillMaxHeight()
                                            .background(tokens.inkPrimary)
                                    )
                                    Spacer(modifier = Modifier.weight((1f - reqFraction).coerceAtLeast(0.01f)))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Training Board
        Text(
            text = stringResource(
                R.string.career_training_board_header_fmt,
                stringResource(competencyLabelRes(selectedFocus))
            ),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.inkPrimary
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TrainingActionType.entries.forEach { action ->
                val spec = CompetencyEngine.optionSpec(action)
                val cost = CompetencyEngine.trainingCost(character, action)
                val eligible = CompetencyEngine.canTrain(character, action)
                val affordable = character.stats.money >= cost
                val canAct = eligible && affordable
                val subtitle = buildString {
                    if (cost > 0) append(formatMoney(cost, character.countryCode)) else append(stringResource(R.string.tile_cost_free))
                    append(" · -${spec.energyCost} EN · +${spec.baseXp} XP")
                }
                LedgeCard(
                    modifier = Modifier.fillMaxWidth(),
                    variant = LedgeCardVariant.RAISED,
                    tone = if (canAct) Tone.POSITIVE else Tone.MUTED,
                    hasLedge = canAct,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(trainingTitleRes(action)),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = tokens.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.inkSecondary
                            )
                        }
                        LedgeButton(
                            text = stringResource(R.string.btn_train_now),
                            onClick = { onTrainCompetency(action, selectedFocus) },
                            enabled = canAct,
                            size = LedgeButtonSize.SMALL,
                            variant = if (canAct) LedgeButtonVariant.PRIMARY else LedgeButtonVariant.SECONDARY,
                            tone = if (canAct) Tone.POSITIVE else Tone.MUTED
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive 12-node Capability Network graph with glowing next-role outlines (Prompt 60).
 */
@Composable
private fun CompetencySkillGraphCard(
    scores: Map<CompetencyType, Int>,
    nextRoleRequired: Set<CompetencyType>,
    selectedFocus: CompetencyType,
    onSelectNode: (CompetencyType) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val rows = remember {
        listOf(
            listOf(CompetencyType.TECHNICAL, CompetencyType.ANALYTICAL, CompetencyType.FINANCE, CompetencyType.CREATIVITY),
            listOf(CompetencyType.ORGANISATION, CompetencyType.COMMUNICATION, CompetencyType.LEADERSHIP, CompetencyType.NEGOTIATION),
            listOf(CompetencyType.MANUAL_TRADE, CompetencyType.CARE_EMPATHY, CompetencyType.SALES, CompetencyType.RESILIENCE)
        )
    }
    val edges = remember {
        listOf(
            (0 to 0) to (0 to 1), (0 to 1) to (0 to 2), (0 to 0) to (0 to 3),
            (0 to 1) to (1 to 1), (0 to 2) to (1 to 3), (0 to 0) to (1 to 0),
            (1 to 0) to (1 to 1), (1 to 1) to (1 to 2), (1 to 2) to (1 to 3),
            (1 to 1) to (2 to 1), (1 to 2) to (2 to 3), (1 to 3) to (2 to 2),
            (2 to 0) to (1 to 0), (2 to 1) to (2 to 2), (2 to 2) to (2 to 3)
        )
    }

    LedgeCard(
        modifier = Modifier.fillMaxWidth(),
        variant = LedgeCardVariant.TINTED,
        tone = Tone.INFO,
        hasLedge = false,
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.skill_graph_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(174.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val colCenters = listOf(0.14f, 0.38f, 0.62f, 0.86f).map { it * size.width }
                    val rowCenters = listOf(0.18f, 0.50f, 0.82f).map { it * size.height }
                    edges.forEach { (a, b) ->
                        drawLine(
                            color = tokens.hairline,
                            start = Offset(colCenters[a.second], rowCenters[a.first]),
                            end = Offset(colCenters[b.second], rowCenters[b.first]),
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    rows.forEachIndexed { rIdx, row ->
                        row.forEachIndexed { cIdx, comp ->
                            if (comp in nextRoleRequired) {
                                drawCircle(
                                    color = tokens.warm.accent.copy(alpha = 0.28f),
                                    radius = 25.dp.toPx(),
                                    center = Offset(colCenters[cIdx], rowCenters[rIdx])
                                )
                            }
                        }
                    }
                }
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.forEach { comp ->
                                val score = (scores[comp] ?: 25).coerceIn(0, 100)
                                val isReq = comp in nextRoleRequired
                                val isSel = comp == selectedFocus
                                val nodeTone = when {
                                    isReq -> Tone.WARM
                                    isSel -> Tone.BRAND
                                    else -> Tone.NEUTRAL
                                }
                                val nodeColors = tokens.resolve(nodeTone)
                                Box(
                                    modifier = Modifier
                                        .size(width = 66.dp, height = 44.dp)
                                        .clip(CircleShape)
                                        .background(nodeColors.container)
                                        .border(
                                            width = if (isReq || isSel) 2.dp else 1.dp,
                                            color = if (isReq) tokens.warm.accent else nodeColors.border,
                                            shape = CircleShape
                                        )
                                        .clickable { onSelectNode(comp) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = competencyShortTag(comp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.inkPrimary,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "$score",
                                            style = TabularFigures,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = nodeColors.accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Text(
                text = stringResource(R.string.skill_graph_legend),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.inkSecondary
            )
        }
    }
}

private fun competencyShortTag(type: CompetencyType): String = when (type) {
    CompetencyType.TECHNICAL -> "TECH"
    CompetencyType.ANALYTICAL -> "ANLYT"
    CompetencyType.COMMUNICATION -> "COMM"
    CompetencyType.LEADERSHIP -> "LEAD"
    CompetencyType.CREATIVITY -> "CREAT"
    CompetencyType.SALES -> "SALES"
    CompetencyType.FINANCE -> "FIN"
    CompetencyType.MANUAL_TRADE -> "CRAFT"
    CompetencyType.CARE_EMPATHY -> "CARE"
    CompetencyType.ORGANISATION -> "ORG"
    CompetencyType.NEGOTIATION -> "NEGOT"
    CompetencyType.RESILIENCE -> "RESIL"
}

private fun competencyLabelRes(type: CompetencyType): Int = when (type) {
    CompetencyType.TECHNICAL -> R.string.comp_technical
    CompetencyType.ANALYTICAL -> R.string.comp_analytical
    CompetencyType.COMMUNICATION -> R.string.comp_communication
    CompetencyType.LEADERSHIP -> R.string.comp_leadership
    CompetencyType.CREATIVITY -> R.string.comp_creativity
    CompetencyType.SALES -> R.string.comp_sales
    CompetencyType.FINANCE -> R.string.comp_finance
    CompetencyType.MANUAL_TRADE -> R.string.comp_manual_trade
    CompetencyType.CARE_EMPATHY -> R.string.comp_care_empathy
    CompetencyType.ORGANISATION -> R.string.comp_organisation
    CompetencyType.NEGOTIATION -> R.string.comp_negotiation
    CompetencyType.RESILIENCE -> R.string.comp_resilience
}

private fun competencyTierRes(tier: CompetencyLevelTier): Int = when (tier) {
    CompetencyLevelTier.NOVICE -> R.string.comp_tier_novice
    CompetencyLevelTier.DEVELOPING -> R.string.comp_tier_developing
    CompetencyLevelTier.COMPETENT -> R.string.comp_tier_competent
    CompetencyLevelTier.PROFICIENT -> R.string.comp_tier_proficient
    CompetencyLevelTier.MASTER -> R.string.comp_tier_master
}

private fun trainingTitleRes(action: TrainingActionType): Int = when (action) {
    TrainingActionType.COURSE -> R.string.training_course
    TrainingActionType.CERTIFICATION -> R.string.training_certification
    TrainingActionType.STRETCH_ASSIGNMENT -> R.string.training_stretch
    TrainingActionType.MENTOR_SESSION -> R.string.training_mentor
    TrainingActionType.SELF_STUDY -> R.string.training_self_study
    TrainingActionType.CONFERENCE -> R.string.training_conference
}
