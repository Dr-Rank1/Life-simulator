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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import com.maisha.game.ui.theme.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.WorkplaceAction
import com.maisha.game.data.model.WorkplacePerson
import com.maisha.game.ui.kit.EmptyState
import com.maisha.game.ui.kit.InlineBanner
import com.maisha.game.ui.kit.BannerSeverity
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.SheetScaffoldContent
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone

/**
 * Interactive Workplace Org-Chart sheet backed by [SheetScaffoldContent] (`Column` + `verticalScroll`,
 * zero nested `LazyColumn`s).
 *
 * Hierarchy:
 * 1. Direct Supervisor card anchored at top
 * 2. Reporting line down to the player ("You") node
 * 3. Branching crossbar down to Coworkers grid with mood-synced cached portraits
 *
 * Tapping any node opens [WorkplacePersonActionSheet] built with [SheetScaffold].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkplaceRosterSheet(
    character: Character,
    roster: List<WorkplacePerson>,
    onWorkplaceAction: (String, WorkplaceAction) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    var selectedPerson by remember { mutableStateOf<WorkplacePerson?>(null) }

    val supervisor = roster.firstOrNull { it.isSupervisor }
    val coworkers = roster.filter { !it.isSupervisor }
    val companyName = character.career.companyName ?: stringResource(R.string.career_company_unknown)
    val subtitleText = "$companyName · ${stringResource(R.string.workplace_roster_count, roster.size)}"

    val lineColor = tokens.hairline

    SheetScaffoldContent(
        title = stringResource(R.string.workplace_roster_title),
        subtitle = subtitleText,
        leadingIcon = AppIcons.Career,
        tone = Tone.BRAND,
        onDismiss = onDismiss
    ) {
        if (roster.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.workplace_roster_title),
                body = stringResource(R.string.workplace_org_empty_team),
                icon = AppIcons.Career,
                tone = Tone.NEUTRAL
            )
            return@SheetScaffoldContent
        }

        // Tier 1: Direct Supervisor anchored above
        if (supervisor != null) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                OrgChartPersonCard(
                    person = supervisor,
                    isSupervisor = true,
                    onClick = { selectedPerson = supervisor },
                    modifier = Modifier.fillMaxWidth(0.92f)
                )
            }

            // Vertical reporting stem down to You / Team
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .drawWithCache {
                        onDrawBehind {
                            val cx = size.width / 2f
                            drawLine(
                                color = lineColor,
                                start = Offset(cx, 0f),
                                end = Offset(cx, size.height),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
            )
        }

        // Tier 2: Player anchor badge ("You · Current Role")
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            OrgPlayerAnchorNode(character = character)
        }

        // Branching org connectors + Tier 3: Coworkers around
        if (coworkers.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .drawWithCache {
                        onDrawBehind {
                            val cx = size.width / 2f
                            val leftX = size.width * 0.25f
                            val rightX = size.width * 0.75f
                            val midY = size.height * 0.5f
                            val strokeW = 2.dp.toPx()

                            drawLine(
                                color = lineColor,
                                start = Offset(cx, 0f),
                                end = Offset(cx, midY),
                                strokeWidth = strokeW,
                                cap = StrokeCap.Round
                            )
                            if (coworkers.size == 1) {
                                drawLine(
                                    color = lineColor,
                                    start = Offset(cx, midY),
                                    end = Offset(cx, size.height),
                                    strokeWidth = strokeW,
                                    cap = StrokeCap.Round
                                )
                            } else {
                                drawLine(
                                    color = lineColor,
                                    start = Offset(leftX, midY),
                                    end = Offset(rightX, midY),
                                    strokeWidth = strokeW,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = lineColor,
                                    start = Offset(leftX, midY),
                                    end = Offset(leftX, size.height),
                                    strokeWidth = strokeW,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = lineColor,
                                    start = Offset(rightX, midY),
                                    end = Offset(rightX, size.height),
                                    strokeWidth = strokeW,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
            )

            Text(
                text = stringResource(R.string.section_coworkers),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.inkSecondary,
                modifier = Modifier.padding(bottom = 6.dp)
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                coworkers.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { coworker ->
                            OrgChartPersonCard(
                                person = coworker,
                                isSupervisor = false,
                                onClick = { selectedPerson = coworker },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    // Level-2 modal action sheet for tapped coworker / supervisor
    selectedPerson?.let { person ->
        val actionSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        SheetScaffold(
            title = person.name,
            subtitle = person.role,
            tone = when {
                person.isRival -> Tone.DANGER
                person.isMentor -> Tone.INFO
                person.isSupervisor -> Tone.WARM
                else -> Tone.BRAND
            },
            sheetState = actionSheetState,
            onDismiss = { selectedPerson = null }
        ) {
            WorkplacePersonActionSheetBody(
                person = person,
                onAction = { action ->
                    onWorkplaceAction(person.id, action)
                    selectedPerson = null
                }
            )
        }
    }
}

@Composable
private fun OrgPlayerAnchorNode(
    character: Character,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val brandColors = tokens.resolve(Tone.BRAND)
    val playerExpr = when {
        character.career.stress >= 75f -> Expression.SAD
        character.career.performance >= 70f -> Expression.HAPPY
        else -> Expression.NEUTRAL
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(99.dp))
            .background(brandColors.container)
            .border(BorderStroke(1.5.dp, brandColors.accent), RoundedCornerShape(99.dp))
            .padding(start = 6.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(tokens.surfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            PersonAvatar(
                avatarConfig = character.avatarConfig,
                size = 28,
                age = character.age,
                expression = playerExpr,
                forPlayerCharacter = true,
                useCachedBitmap = true,
                seed = character.name
            )
        }
        Column {
            Text(
                text = "${stringResource(R.string.workplace_org_you)} · ${
                    character.career.currentJob?.title.orEmpty()
                }",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = brandColors.onContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrgChartPersonCard(
    person: WorkplacePerson,
    isSupervisor: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val moodExpression = rememberWorkplaceMood(person)
    val cardTone = when {
        person.isRival -> Tone.DANGER
        person.isMentor -> Tone.INFO
        isSupervisor -> Tone.WARM
        person.relationshipLevel >= 65 -> Tone.POSITIVE
        else -> Tone.NEUTRAL
    }
    val bondColor = when {
        person.relationshipLevel >= 65 -> tokens.positive.accent
        person.relationshipLevel <= 30 -> tokens.danger.accent
        else -> tokens.brand.accent
    }
    val cardCd = stringResource(
        R.string.workplace_org_cd_fmt,
        person.name,
        person.role,
        person.relationshipLevel
    )

    LedgeCard(
        modifier = modifier.alpha(if (person.interactedThisYear) 0.78f else 1f),
        variant = if (isSupervisor || person.isMentor || person.isRival) {
            LedgeCardVariant.TINTED
        } else {
            LedgeCardVariant.RAISED
        },
        tone = cardTone,
        hasLedge = !person.interactedThisYear,
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(10.dp),
        onClick = onClick,
        contentDescription = cardCd
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isSupervisor) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(tokens.surfaceSunken)
                            .border(BorderStroke(1.5.dp, bondColor), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        PersonAvatar(
                            avatarConfig = person.avatarConfig,
                            size = 42,
                            age = 42,
                            expression = moodExpression,
                            useCachedBitmap = true,
                            seed = person.id
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = person.name,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${stringResource(R.string.workplace_org_supervisor)} · ${person.role}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (person.interactedThisYear) {
                        Icon(
                            imageVector = AppIcons.CooldownRing,
                            contentDescription = stringResource(R.string.badge_interacted_this_year),
                            tint = tokens.inkTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .align(Alignment.Center)
                                .clip(CircleShape)
                                .background(tokens.surfaceSunken)
                                .border(BorderStroke(1.5.dp, bondColor), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            PersonAvatar(
                                avatarConfig = person.avatarConfig,
                                size = 40,
                                age = 30,
                                expression = moodExpression,
                                useCachedBitmap = true,
                                seed = person.id
                            )
                        }
                        if (person.interactedThisYear) {
                            Icon(
                                imageVector = AppIcons.CooldownRing,
                                contentDescription = stringResource(R.string.badge_interacted_this_year),
                                tint = tokens.inkTertiary,
                                modifier = Modifier
                                    .size(15.dp)
                                    .align(Alignment.TopEnd)
                            )
                        }
                    }

                    Text(
                        text = person.name,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = person.role,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Role / Persona / Status Badges
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isSupervisor) {
                    StatusPill(
                        label = stringResource(R.string.badge_boss),
                        tone = Tone.WARM
                    )
                }
                if (person.isRival) {
                    StatusPill(
                        label = stringResource(R.string.badge_rival),
                        tone = Tone.DANGER
                    )
                }
                if (person.isMentor) {
                    StatusPill(
                        label = stringResource(R.string.badge_mentor),
                        tone = Tone.INFO
                    )
                }
                if (!isSupervisor && !person.isRival && !person.isMentor) {
                    StatusPill(
                        label = stringResource(personaTagRes(person)),
                        tone = Tone.NEUTRAL
                    )
                }
            }

            // Bond meter
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.stat_relationship),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = tokens.inkSecondary
                    )
                    Text(
                        text = "${person.relationshipLevel}%",
                        style = TabularFigures.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = bondColor
                        )
                    )
                }
                LinearProgressIndicator(
                    progress = { person.relationshipLevel.coerceIn(0, 100) / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = bondColor,
                    trackColor = tokens.surfaceSunken
                )
            }
        }
    }
}

@Composable
private fun WorkplacePersonActionSheetBody(
    person: WorkplacePerson,
    onAction: (WorkplaceAction) -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val moodExpression = rememberWorkplaceMood(person)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(tokens.surfaceSunken)
                .border(BorderStroke(2.dp, tokens.brand.border), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            PersonAvatar(
                avatarConfig = person.avatarConfig,
                size = 68,
                age = if (person.isSupervisor) 42 else 32,
                expression = moodExpression,
                useCachedBitmap = true,
                seed = person.id
            )
        }

        if (person.isRival) {
            InlineBanner(
                message = stringResource(R.string.reactive_rival_desc),
                title = stringResource(R.string.badge_rival),
                severity = BannerSeverity.ERROR
            )
        } else if (person.isMentor) {
            InlineBanner(
                message = stringResource(R.string.reactive_mentor_desc),
                title = stringResource(R.string.badge_mentor),
                severity = BannerSeverity.INFO
            )
        }

        // Relationship / Competence / Strictness readouts
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OrgMetricPill(
                label = stringResource(R.string.stat_relationship),
                value = "${person.relationshipLevel}%",
                tone = Tone.POSITIVE,
                modifier = Modifier.weight(1f)
            )
            OrgMetricPill(
                label = stringResource(R.string.stat_competence),
                value = "${person.competence}%",
                tone = Tone.BRAND,
                modifier = Modifier.weight(1f)
            )
            OrgMetricPill(
                label = stringResource(R.string.stat_strictness),
                value = "${person.strictness}%",
                tone = if (person.strictness > 65) Tone.DANGER else Tone.WARM,
                modifier = Modifier.weight(1f)
            )
        }

        // Persona quote card
        val dialogueRes = if (person.isSupervisor) {
            when {
                person.relationshipLevel >= 65 -> R.string.npc_dialogue_mgr_pleased
                person.relationshipLevel <= 35 -> R.string.npc_dialogue_mgr_critical
                else -> R.string.npc_dialogue_mgr_neutral
            }
        } else {
            if (person.relationshipLevel >= 50) {
                R.string.npc_dialogue_coworker_friendly
            } else {
                R.string.npc_dialogue_coworker_aloof
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.surfaceSunken)
                .border(BorderStroke(0.5.dp, tokens.hairline), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusPill(
                label = stringResource(personaTagRes(person)),
                tone = Tone.NEUTRAL
            )
            Text(
                text = stringResource(dialogueRes),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary,
                fontStyle = FontStyle.Italic,
                modifier = Modifier.weight(1f)
            )
        }

        if (person.interactedThisYear) {
            InlineBanner(
                message = stringResource(R.string.msg_already_interacted_this_year, person.name),
                severity = BannerSeverity.WARNING
            )
        }

        val canInteract = !person.interactedThisYear

        WorkplaceActionButton(
            label = stringResource(R.string.action_schmooze),
            subtitle = stringResource(R.string.action_schmooze_desc),
            icon = AppIcons.Compliment,
            tone = Tone.POSITIVE,
            riskLabel = stringResource(R.string.badge_risk_low),
            riskTone = Tone.POSITIVE,
            extraBadge = stringResource(R.string.badge_cooldown_yearly),
            enabled = canInteract,
            onClick = { onAction(WorkplaceAction.SCHMOOZE) }
        )

        WorkplaceActionButton(
            label = stringResource(R.string.action_mentor_request),
            subtitle = stringResource(R.string.action_mentor_request_desc),
            icon = AppIcons.Advice,
            tone = Tone.WARM,
            riskLabel = stringResource(R.string.badge_risk_low),
            riskTone = Tone.POSITIVE,
            enabled = canInteract,
            onClick = { onAction(WorkplaceAction.MENTOR_REQUEST) }
        )

        WorkplaceActionButton(
            label = stringResource(R.string.action_pitch_project),
            subtitle = stringResource(R.string.action_pitch_project_desc),
            icon = AppIcons.Career,
            tone = Tone.BRAND,
            riskLabel = stringResource(R.string.badge_risk_med),
            riskTone = Tone.WARM,
            enabled = canInteract,
            onClick = { onAction(WorkplaceAction.PITCH_PROJECT) }
        )

        if (person.isSupervisor) {
            WorkplaceActionButton(
                label = stringResource(R.string.action_ask_raise),
                subtitle = stringResource(R.string.action_ask_raise_desc),
                icon = AppIcons.Money,
                tone = Tone.WARM,
                riskLabel = stringResource(R.string.badge_risk_med),
                riskTone = Tone.WARM,
                extraBadge = stringResource(R.string.badge_req_rapport),
                enabled = canInteract,
                onClick = { onAction(WorkplaceAction.ASK_RAISE) }
            )

            WorkplaceActionButton(
                label = stringResource(R.string.action_ask_promotion),
                subtitle = stringResource(R.string.action_ask_promotion_desc),
                icon = AppIcons.HeirCrown,
                tone = Tone.BRAND,
                riskLabel = stringResource(R.string.badge_risk_high),
                riskTone = Tone.DANGER,
                extraBadge = stringResource(R.string.badge_req_performance),
                enabled = canInteract,
                onClick = { onAction(WorkplaceAction.ASK_PROMOTION) }
            )
        } else {
            WorkplaceActionButton(
                label = stringResource(R.string.action_collaborate),
                subtitle = stringResource(R.string.action_collaborate_desc),
                icon = AppIcons.Career,
                tone = Tone.BRAND,
                riskLabel = stringResource(R.string.badge_risk_low),
                riskTone = Tone.POSITIVE,
                enabled = canInteract,
                onClick = { onAction(WorkplaceAction.COLLABORATE) }
            )

            WorkplaceActionButton(
                label = stringResource(R.string.action_office_romance),
                subtitle = stringResource(R.string.action_office_romance_desc),
                icon = Icons.Rounded.Favorite,
                tone = Tone.DANGER,
                riskLabel = stringResource(R.string.badge_risk_med),
                riskTone = Tone.WARM,
                enabled = canInteract,
                onClick = { onAction(WorkplaceAction.OFFICE_ROMANCE) }
            )
        }

        WorkplaceActionButton(
            label = stringResource(R.string.action_office_prank),
            subtitle = stringResource(R.string.action_office_prank_desc),
            icon = Icons.Rounded.Person,
            tone = Tone.WARNING,
            riskLabel = stringResource(R.string.badge_risk_high),
            riskTone = Tone.DANGER,
            enabled = canInteract,
            onClick = { onAction(WorkplaceAction.PRANK) }
        )

        WorkplaceActionButton(
            label = stringResource(R.string.action_report_hr),
            subtitle = stringResource(R.string.action_report_hr_desc),
            icon = AppIcons.UnderworldHeat,
            tone = Tone.DANGER,
            riskLabel = stringResource(R.string.badge_risk_high),
            riskTone = Tone.DANGER,
            enabled = canInteract,
            onClick = { onAction(WorkplaceAction.REPORT_HR) }
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun OrgMetricPill(
    label: String,
    value: String,
    tone: Tone,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val colors = tokens.resolve(tone)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.container)
            .border(BorderStroke(1.dp, colors.border), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = TabularFigures.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = colors.accent
            ),
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = tokens.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun WorkplaceActionButton(
    label: String,
    subtitle: String,
    icon: ImageVector,
    tone: Tone,
    riskLabel: String,
    riskTone: Tone,
    enabled: Boolean,
    onClick: () -> Unit,
    extraBadge: String? = null
) {
    val tokens = MaishaKitTheme.tokens
    val toneColors = tokens.resolve(if (enabled) tone else Tone.MUTED)

    LedgeCard(
        variant = if (enabled) LedgeCardVariant.RAISED else LedgeCardVariant.FLAT,
        tone = if (enabled) Tone.NEUTRAL else Tone.MUTED,
        hasLedge = enabled,
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        onClick = onClick,
        enabled = enabled,
        contentDescription = "$label. $subtitle"
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(toneColors.container)
                    .border(BorderStroke(1.dp, toneColors.border), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = toneColors.accent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (enabled) tokens.inkPrimary else tokens.inkTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    StatusPill(
                        label = riskLabel,
                        tone = riskTone
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) tokens.inkSecondary else tokens.inkTertiary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!extraBadge.isNullOrBlank()) {
                    StatusPill(
                        label = extraBadge,
                        tone = Tone.INFO
                    )
                }
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = tokens.inkTertiary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun rememberWorkplaceMood(person: WorkplacePerson): Expression = when {
    person.isRival || person.relationshipLevel <= 25 -> Expression.ANGRY
    person.relationshipLevel <= 40 -> Expression.SAD
    person.relationshipLevel >= 65 -> Expression.HAPPY
    else -> Expression.NEUTRAL
}

private fun personaTagRes(person: WorkplacePerson): Int = if (person.isSupervisor) {
    when {
        person.strictness >= 70 -> R.string.npc_tag_strict_mgr
        person.relationshipLevel >= 65 -> R.string.npc_tag_supportive_mgr
        else -> R.string.npc_tag_chill_mgr
    }
} else {
    when {
        person.competence >= 75 -> R.string.npc_tag_ambitious_coworker
        person.relationshipLevel >= 50 -> R.string.npc_tag_reliable_coworker
        else -> R.string.npc_tag_slacker_coworker
    }
}
