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
import com.maisha.game.data.model.ExecDecisionType
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.ManagerReportAction
import com.maisha.game.data.model.TeamHierarchyTier
import com.maisha.game.data.model.WorkplaceAction
import com.maisha.game.data.model.WorkplacePerson
import com.maisha.game.ui.kit.BannerSeverity
import com.maisha.game.ui.kit.EmptyState
import com.maisha.game.ui.kit.InlineBanner
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.MiniStatOrb
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.SheetScaffoldContent
import com.maisha.game.ui.kit.StatOrbData
import com.maisha.game.ui.kit.StatOrbRow
import com.maisha.game.ui.kit.StatusPill
import kotlinx.collections.immutable.persistentListOf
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
        context = com.maisha.game.ui.theme.MaishaContext.CAREER,
        onDismiss = onDismiss
    ) {
        if (roster.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.workplace_roster_title),
                body = stringResource(R.string.workplace_org_empty_team),
                icon = AppIcons.Career,
                tone = Tone.NEUTRAL,
                vectorIllustration = { JuaMascot(pose = JuaPose.IDLE, size = 56.dp) }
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

        WorkplaceV2PanelsSection(
            character = character,
            roster = roster
        )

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
                character = character,
                person = person,
                onAction = { action ->
                    onWorkplaceAction(person.id, action)
                    selectedPerson = null
                },
                onClose = { selectedPerson = null }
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

                    DeskPropBadge(
                        kind = DeskPropKind.SUPERVISOR_LAMP,
                        size = 24.dp
                    )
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
                        DeskPropBadge(
                            kind = when {
                                person.isRival -> DeskPropKind.RIVAL_FLASH_NOTES
                                person.isMentor -> DeskPropKind.MENTOR_BOOK_MUG
                                else -> DeskPropKind.COWORKER_LAPTOP
                            },
                            size = 22.dp,
                            modifier = Modifier.align(Alignment.TopStart)
                        )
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
                if (person.tier == TeamHierarchyTier.SKIP_LEVEL) {
                    StatusPill(
                        label = stringResource(R.string.workplace_tier_skip),
                        tone = Tone.WARM
                    )
                }
                if (person.tier == TeamHierarchyTier.DIRECT_REPORT) {
                    StatusPill(
                        label = stringResource(R.string.workplace_tier_report),
                        tone = Tone.BRAND
                    )
                }
                if (person.isProtege) {
                    StatusPill(
                        label = stringResource(R.string.workplace_protege_fmt, person.protegeProgress),
                        tone = Tone.POSITIVE
                    )
                }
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
                val traitTag = person.personalityTags.firstOrNull()
                if (traitTag != null) {
                    StatusPill(
                        label = traitTag,
                        tone = Tone.NEUTRAL
                    )
                } else if (!isSupervisor && !person.isRival && !person.isMentor) {
                    StatusPill(
                        label = stringResource(personaTagRes(person)),
                        tone = Tone.NEUTRAL
                    )
                }
            }

            // Bond meter with MiniStatOrb
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniStatOrb(
                    label = stringResource(R.string.stat_relationship),
                    value = person.relationshipLevel,
                    icon = AppIcons.Relationship,
                    size = 24.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkplaceV2PanelsSection(
    character: Character,
    roster: List<WorkplacePerson>
) {
    val tokens = MaishaKitTheme.tokens
    val career2Actions = LocalCareer2Actions.current
    val level = character.career.currentJob?.level ?: 1
    val contention = character.career.activeRivalContention
    val mgmt = character.career.managementState
    val activeMentor = roster.firstOrNull { it.id == character.career.mentorPersonId || (it.isMentor && it.relationshipLevel >= 55) }
    val activeProteges = roster.filter { it.isProtege }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (contention != null && !contention.playerWon && contention.resolvedResponse == null) {
            LedgeCard(
                variant = LedgeCardVariant.TINTED,
                tone = Tone.DANGER,
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.workplace_rival_loss_title_fmt, contention.rivalName, contention.targetLevel),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = stringResource(R.string.workplace_rival_loss_desc_fmt, contention.playerScore, contention.rivalScore),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LedgeButton(
                            text = stringResource(R.string.workplace_rival_stay),
                            onClick = { career2Actions.onResolveRivalLoss("STAY") },
                            variant = LedgeButtonVariant.PRIMARY,
                            size = LedgeButtonSize.SMALL
                        )
                        LedgeButton(
                            text = stringResource(R.string.workplace_rival_leave),
                            onClick = { career2Actions.onResolveRivalLoss("LEAVE") },
                            variant = LedgeButtonVariant.SECONDARY,
                            size = LedgeButtonSize.SMALL
                        )
                        LedgeButton(
                            text = stringResource(R.string.workplace_rival_sabotage),
                            onClick = { career2Actions.onResolveRivalLoss("SABOTAGE") },
                            variant = LedgeButtonVariant.DANGER,
                            size = LedgeButtonSize.SMALL
                        )
                    }
                }
            }
        }

        LedgeCard(
            variant = LedgeCardVariant.RAISED,
            tone = Tone.INFO,
            cornerRadius = 14.dp,
            contentPadding = PaddingValues(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.workplace_mentor_tree_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                Text(
                    text = if (activeMentor != null) {
                        stringResource(R.string.workplace_mentor_active_fmt, "${activeMentor.name} (${activeMentor.role})")
                    } else {
                        stringResource(R.string.workplace_mentor_none)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
                StatusPill(
                    label = stringResource(R.string.workplace_protege_stats_fmt, mgmt.protegeGraduations, mgmt.legacyMentorshipPoints),
                    tone = Tone.POSITIVE
                )
                activeProteges.forEach { protege ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "${protege.name} · ${protege.protegeProgress}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.inkPrimary
                        )
                        LinearProgressIndicator(
                            progress = { protege.protegeProgress.coerceIn(0, 100) / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = tokens.positive.accent,
                            trackColor = tokens.surfaceSunken
                        )
                    }
                }
            }
        }

        if (level >= 5) {
            LedgeCard(
                variant = LedgeCardVariant.TINTED,
                tone = Tone.BRAND,
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.workplace_mgmt_desk_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = stringResource(R.string.workplace_mgmt_metrics_fmt, mgmt.teamMorale, mgmt.teamDelivery, mgmt.totalHiresMade),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LedgeButton(
                            text = stringResource(R.string.workplace_mgmt_hire_btn),
                            onClick = { career2Actions.onManagerAction(null, ManagerReportAction.HIRE_REPORT) },
                            enabled = ("HIRE_REPORT:TEAM" !in mgmt.managementActionsDoneThisYear),
                            variant = LedgeButtonVariant.PRIMARY,
                            size = LedgeButtonSize.SMALL
                        )
                        LedgeButton(
                            text = stringResource(R.string.workplace_mgmt_conflict_btn),
                            onClick = { career2Actions.onManagerAction(null, ManagerReportAction.RESOLVE_CONFLICT) },
                            enabled = ("RESOLVE_CONFLICT:TEAM" !in mgmt.managementActionsDoneThisYear),
                            variant = LedgeButtonVariant.SECONDARY,
                            size = LedgeButtonSize.SMALL
                        )
                    }
                }
            }
        }

        if (level >= 7) {
            LedgeCard(
                variant = LedgeCardVariant.TINTED,
                tone = Tone.WARM,
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.workplace_exec_board_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = stringResource(R.string.workplace_exec_rapport_fmt, mgmt.boardRapport, mgmt.activeExecDecisions.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                    mgmt.activeExecDecisions.forEach { dec ->
                        StatusPill(
                            label = "${dec.title} (${dec.yearsRemaining}y)",
                            tone = Tone.INFO
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LedgeButton(
                            text = stringResource(R.string.workplace_exec_expand),
                            onClick = { career2Actions.onExecuteExecDecision(ExecDecisionType.EXPAND_DIVISION) },
                            enabled = mgmt.execActionsDoneThisYear < 1,
                            variant = LedgeButtonVariant.PRIMARY,
                            size = LedgeButtonSize.SMALL
                        )
                        LedgeButton(
                            text = stringResource(R.string.workplace_exec_restructure),
                            onClick = { career2Actions.onExecuteExecDecision(ExecDecisionType.COST_RESTRUCTURE) },
                            enabled = mgmt.execActionsDoneThisYear < 1,
                            variant = LedgeButtonVariant.SECONDARY,
                            size = LedgeButtonSize.SMALL
                        )
                        LedgeButton(
                            text = stringResource(R.string.workplace_exec_acquire),
                            onClick = { career2Actions.onExecuteExecDecision(ExecDecisionType.ACQUIRE_COMPETITOR) },
                            enabled = mgmt.execActionsDoneThisYear < 1,
                            variant = LedgeButtonVariant.SECONDARY,
                            size = LedgeButtonSize.SMALL
                        )
                        LedgeButton(
                            text = stringResource(R.string.workplace_exec_pivot),
                            onClick = { career2Actions.onExecuteExecDecision(ExecDecisionType.STRATEGIC_PIVOT) },
                            enabled = mgmt.execActionsDoneThisYear < 1,
                            variant = LedgeButtonVariant.SECONDARY,
                            size = LedgeButtonSize.SMALL
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkplacePersonActionSheetBody(
    character: Character,
    person: WorkplacePerson,
    onAction: (WorkplaceAction) -> Unit,
    onClose: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val career2Actions = LocalCareer2Actions.current
    val roleLevel = character.career.currentJob?.level ?: 1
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

        // Relationship / Competence / Strictness readouts via Enamel Glass StatOrbs
        StatOrbRow(
            items = persistentListOf(
                StatOrbData(
                    id = "work_rel_${person.id}",
                    label = stringResource(R.string.stat_relationship),
                    value = person.relationshipLevel,
                    icon = AppIcons.Relationship
                ),
                StatOrbData(
                    id = "work_comp_${person.id}",
                    label = stringResource(R.string.stat_competence),
                    value = person.competence,
                    icon = AppIcons.Performance
                ),
                StatOrbData(
                    id = "work_strict_${person.id}",
                    label = stringResource(R.string.stat_strictness),
                    value = person.strictness,
                    icon = AppIcons.CourtGavel,
                    invertPolarity = true
                )
            ),
            orbSize = 52.dp
        )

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

        if (roleLevel >= 4 && !person.isSupervisor && !person.isRival && person.tier != TeamHierarchyTier.SKIP_LEVEL && !person.isProtege) {
            WorkplaceActionButton(
                label = stringResource(R.string.action_adopt_protege),
                subtitle = stringResource(R.string.action_adopt_protege_desc),
                icon = AppIcons.Advice,
                tone = Tone.POSITIVE,
                riskLabel = stringResource(R.string.badge_risk_low),
                riskTone = Tone.POSITIVE,
                enabled = canInteract,
                onClick = {
                    career2Actions.onAdoptProtege(person.id)
                    onClose()
                }
            )
        }

        if (roleLevel >= 5 && !person.isSupervisor && person.tier != TeamHierarchyTier.SKIP_LEVEL) {
            WorkplaceActionButton(
                label = stringResource(R.string.action_mgr_coach),
                subtitle = stringResource(R.string.action_mgr_coach_desc),
                icon = AppIcons.Career,
                tone = Tone.POSITIVE,
                riskLabel = stringResource(R.string.badge_risk_low),
                riskTone = Tone.POSITIVE,
                enabled = canInteract,
                onClick = {
                    career2Actions.onManagerAction(person.id, ManagerReportAction.COACH)
                    onClose()
                }
            )
            WorkplaceActionButton(
                label = stringResource(R.string.action_mgr_promote),
                subtitle = stringResource(R.string.action_mgr_promote_desc),
                icon = AppIcons.HeirCrown,
                tone = Tone.BRAND,
                riskLabel = stringResource(R.string.badge_risk_low),
                riskTone = Tone.POSITIVE,
                enabled = canInteract && person.reportPerformance >= 68,
                onClick = {
                    career2Actions.onManagerAction(person.id, ManagerReportAction.PROMOTE_REPORT)
                    onClose()
                }
            )
            WorkplaceActionButton(
                label = stringResource(R.string.action_mgr_delegate),
                subtitle = stringResource(R.string.action_mgr_delegate_desc),
                icon = AppIcons.Performance,
                tone = Tone.INFO,
                riskLabel = stringResource(R.string.badge_risk_med),
                riskTone = Tone.WARM,
                enabled = canInteract,
                onClick = {
                    career2Actions.onManagerAction(person.id, ManagerReportAction.DELEGATE)
                    onClose()
                }
            )
            WorkplaceActionButton(
                label = stringResource(R.string.action_mgr_discipline),
                subtitle = stringResource(R.string.action_mgr_discipline_desc),
                icon = AppIcons.CourtGavel,
                tone = Tone.WARNING,
                riskLabel = stringResource(R.string.badge_risk_med),
                riskTone = Tone.WARM,
                enabled = canInteract,
                onClick = {
                    career2Actions.onManagerAction(person.id, ManagerReportAction.DISCIPLINE)
                    onClose()
                }
            )
            WorkplaceActionButton(
                label = stringResource(R.string.action_mgr_fire),
                subtitle = stringResource(R.string.action_mgr_fire_desc),
                icon = AppIcons.UnderworldHeat,
                tone = Tone.DANGER,
                riskLabel = stringResource(R.string.badge_risk_high),
                riskTone = Tone.DANGER,
                enabled = canInteract,
                onClick = {
                    career2Actions.onManagerAction(person.id, ManagerReportAction.FIRE_REPORT)
                    onClose()
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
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
