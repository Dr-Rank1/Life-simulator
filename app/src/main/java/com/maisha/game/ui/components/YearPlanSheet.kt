package com.maisha.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.ProjectStatus
import com.maisha.game.data.model.StretchProject
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.data.model.YearPlan
import com.maisha.game.domain.career.WorkYearEngine
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaContext
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney

/**
 * Prompt 48 interactive Year Plan sheet:
 * - 10 Effort Point budget distributed across 5 pillars with live prediction readout
 * - One-tap Auto presets reproducing Coast / Normal / Grind parity
 * - 1–3 year optional Stretch Projects shareable with coworkers
 */
@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun YearPlanSheet(
    character: Character,
    onSetYearPlan: (YearPlan) -> Unit,
    onApplyAutoPreset: (WorkEffort) -> Unit,
    onStartStretchProject: (StretchProject) -> Unit,
    onShareStretchProject: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    var draftPlan by remember(character.career.yearPlan) {
        mutableStateOf(character.career.yearPlan)
    }
    val remaining = (YearPlan.DEFAULT_EFFORT_BUDGET - draftPlan.totalPoints).coerceAtLeast(0)
    val prediction = remember(draftPlan, character.career.roleId, character.career.competencies) {
        WorkYearEngine.predictYearPlan(character, draftPlan)
    }
    val catalog = remember(character.age, character.career.industryId) {
        WorkYearEngine.availableStretchProjects(character)
    }

    SheetScaffold(
        title = stringResource(R.string.year_plan_sheet_title),
        subtitle = stringResource(R.string.year_plan_sheet_subtitle),
        leadingIcon = AppIcons.Career,
        tone = Tone.BRAND,
        context = MaishaContext.CAREER,
        onDismiss = onDismiss
    ) {
        // Auto preset quick toggles
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.year_plan_auto_label),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WorkEffort.entries.forEach { effort ->
                    val selected = !character.career.yearPlanCustomizedThisYear &&
                        character.career.plannedWorkEffort == effort
                    FilterChip(
                        selected = selected,
                        onClick = {
                            draftPlan = YearPlan.forEffort(effort)
                            onApplyAutoPreset(effort)
                        },
                        label = {
                            Text(
                                text = when (effort) {
                                    WorkEffort.COAST -> stringResource(R.string.work_effort_coast)
                                    WorkEffort.NORMAL -> stringResource(R.string.work_effort_normal)
                                    WorkEffort.GRIND -> stringResource(R.string.work_effort_grind)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 10-Point Budget & Live Prediction Strip
        LedgeCard(
            variant = LedgeCardVariant.TINTED,
            tone = Tone.BRAND,
            hasLedge = false,
            contentPadding = PaddingValues(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.year_plan_pillars_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary
                    )
                    StatusPill(
                        label = stringResource(
                            R.string.year_plan_budget_fmt,
                            draftPlan.totalPoints,
                            YearPlan.DEFAULT_EFFORT_BUDGET
                        ),
                        tone = if (remaining == 0) Tone.POSITIVE else Tone.INFO
                    )
                }

                EffortStepperRow(
                    label = stringResource(R.string.year_plan_pillar_core),
                    value = draftPlan.coreDuties,
                    canIncrement = remaining > 0 && draftPlan.coreDuties < 8,
                    canDecrement = draftPlan.coreDuties > 0,
                    onChange = { draftPlan = draftPlan.copy(coreDuties = it) }
                )
                EffortStepperRow(
                    label = stringResource(R.string.year_plan_pillar_stretch),
                    value = draftPlan.stretchProjects,
                    canIncrement = remaining > 0 && draftPlan.stretchProjects < 6,
                    canDecrement = draftPlan.stretchProjects > 0,
                    onChange = { draftPlan = draftPlan.copy(stretchProjects = it) }
                )
                EffortStepperRow(
                    label = stringResource(R.string.year_plan_pillar_learning),
                    value = draftPlan.learning,
                    canIncrement = remaining > 0 && draftPlan.learning < 6,
                    canDecrement = draftPlan.learning > 0,
                    onChange = { draftPlan = draftPlan.copy(learning = it) }
                )
                EffortStepperRow(
                    label = stringResource(R.string.year_plan_pillar_networking),
                    value = draftPlan.networking,
                    canIncrement = remaining > 0 && draftPlan.networking < 6,
                    canDecrement = draftPlan.networking > 0,
                    onChange = { draftPlan = draftPlan.copy(networking = it) }
                )
                EffortStepperRow(
                    label = stringResource(R.string.year_plan_pillar_wellbeing),
                    value = draftPlan.wellbeing,
                    canIncrement = remaining > 0 && draftPlan.wellbeing < 8,
                    canDecrement = draftPlan.wellbeing > 0,
                    onChange = { draftPlan = draftPlan.copy(wellbeing = it) }
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        label = stringResource(R.string.year_plan_pred_perf_fmt, prediction.expectedPerfDelta),
                        tone = if (prediction.expectedPerfDelta >= 0) Tone.POSITIVE else Tone.WARNING
                    )
                    StatusPill(
                        label = stringResource(R.string.year_plan_pred_xp_fmt, prediction.expectedCompetencyXp),
                        tone = Tone.INFO
                    )
                    StatusPill(
                        label = stringResource(R.string.year_plan_pred_burnout_fmt, prediction.burnoutRiskPct),
                        tone = if (prediction.burnoutRiskPct >= 65) Tone.DANGER else Tone.NEUTRAL
                    )
                    StatusPill(
                        label = stringResource(R.string.year_plan_pred_rel_fmt, prediction.relationshipDelta),
                        tone = if (prediction.relationshipDelta >= 0) Tone.POSITIVE else Tone.WARNING
                    )
                }

                LedgeButton(
                    text = stringResource(R.string.year_plan_apply_btn),
                    onClick = {
                        onSetYearPlan(draftPlan)
                        onDismiss()
                    },
                    variant = LedgeButtonVariant.PRIMARY,
                    tone = Tone.BRAND,
                    size = LedgeButtonSize.MEDIUM,
                    fillMaxWidth = true
                )
            }
        }

        // Optional Stretch Projects Section
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.year_plan_stretch_header),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.inkPrimary
            )

            val activeProjects = character.career.activeStretchProjects.filter { it.status == ProjectStatus.ACTIVE }
            val potentialPartner = character.career.workplaceRoster.firstOrNull { p ->
                activeProjects.none { p.id in it.sharedWithPersonIds }
            }

            activeProjects.forEach { proj ->
                val scaledBonus = EconomyScaler.scaleAmount(proj.bonusCashKenya, character.countryCode)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.pastels.honey.container,
                    border = BorderStroke(1.dp, tokens.pastels.honey.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = proj.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = tokens.inkPrimary,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            StatusPill(
                                label = stringResource(
                                    R.string.year_plan_stretch_active_badge,
                                    proj.yearsCompleted,
                                    proj.durationYears
                                ),
                                tone = Tone.WARM
                            )
                        }
                        Text(
                            text = "Risk ${proj.riskPct}% · +${formatMoney(scaledBonus, character.countryCode)} payout",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary
                        )
                        if (potentialPartner != null && potentialPartner.id !in proj.sharedWithPersonIds) {
                            LedgeButton(
                                text = stringResource(R.string.year_plan_stretch_share_btn, potentialPartner.name),
                                onClick = { onShareStretchProject(proj.id, potentialPartner.id) },
                                variant = LedgeButtonVariant.SECONDARY,
                                size = LedgeButtonSize.SMALL,
                                fillMaxWidth = true
                            )
                        }
                    }
                }
            }

            if (activeProjects.size < 2) {
                catalog.filter { tpl -> activeProjects.none { it.title == tpl.title } }.forEach { tpl ->
                    val scaledBonus = EconomyScaler.scaleAmount(tpl.bonusCashKenya, character.countryCode)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.surface,
                        border = BorderStroke(1.dp, tokens.hairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tpl.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${tpl.durationYears} yr · Risk ${tpl.riskPct}% · +${formatMoney(scaledBonus, character.countryCode)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.inkSecondary
                                )
                            }
                            LedgeButton(
                                text = stringResource(R.string.year_plan_stretch_launch_btn),
                                onClick = { onStartStretchProject(tpl) },
                                variant = LedgeButtonVariant.PRIMARY,
                                tone = Tone.BRAND,
                                size = LedgeButtonSize.SMALL
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EffortStepperRow(
    label: String,
    value: Int,
    canIncrement: Boolean,
    canDecrement: Boolean,
    onChange: (Int) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = tokens.inkPrimary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LedgeButton(
                text = "-",
                onClick = { onChange((value - 1).coerceAtLeast(0)) },
                enabled = canDecrement,
                variant = LedgeButtonVariant.SECONDARY,
                size = LedgeButtonSize.SMALL
            )
            Text(
                text = "$value",
                style = TabularFigures.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
            )
            LedgeButton(
                text = "+",
                onClick = { onChange(value + 1) },
                enabled = canIncrement,
                variant = LedgeButtonVariant.SECONDARY,
                size = LedgeButtonSize.SMALL
            )
        }
    }
}
