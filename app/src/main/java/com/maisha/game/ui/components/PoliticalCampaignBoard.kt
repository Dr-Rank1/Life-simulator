// app/src/main/java/com/maisha/game/ui/components/PoliticalCampaignBoard.kt
package com.maisha.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.model.CampaignAgenda
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.PoliticalOffice
import com.maisha.game.data.model.TaxPolicyType
import com.maisha.game.domain.PoliticsEngine
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.TealPrimary
import com.maisha.game.util.formatMoney
import kotlin.math.roundToInt
import com.maisha.game.ui.theme.MaishaKitTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PoliticalCampaignBoard(
    character: Character,
    politicsEngine: PoliticsEngine,
    onStartCampaign: (PoliticalOffice, CampaignAgenda, Int) -> Unit,
    onHoldRally: () -> Unit,
    onFundraise: () -> Unit,
    onCastBallots: () -> Unit,
    onStateAddress: () -> Unit,
    onSignatureReform: (CampaignAgenda) -> Unit,
    onHandleScandal: (Boolean) -> Unit,
    onResignOffice: () -> Unit,
    onPassTaxPolicy: (TaxPolicyType) -> Unit,
    modifier: Modifier = Modifier
) {
    val politics = character.politics

    val currentFlowStep = when {
        politics.currentOffice != null -> 3 // In Office
        politics.campaignActiveFor != null -> 1 // Campaigning
        politics.termsServed > 0 -> 4 // Term Legacy
        else -> 0 // Candidacy
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Universal Campaign-to-Office Flow Banner
        PoliticalTrajectoryFlowBanner(
            activeStepIndex = currentFlowStep,
            modifier = Modifier.fillMaxWidth()
        )

        when {
            // State 1: Currently Holding Public Office
            politics.currentOffice != null -> {
                OfficeholderDashboard(
                    character = character,
                    office = politics.currentOffice,
                    onStateAddress = onStateAddress,
                    onSignatureReform = onSignatureReform,
                    onHandleScandal = onHandleScandal,
                    onResignOffice = onResignOffice,
                    onPassTaxPolicy = onPassTaxPolicy,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // State 2: Actively Running an Election Campaign
            politics.campaignActiveFor != null -> {
                ActiveCampaignDashboard(
                    character = character,
                    targetOffice = politics.campaignActiveFor,
                    politicsEngine = politicsEngine,
                    onHoldRally = onHoldRally,
                    onFundraise = onFundraise,
                    onCastBallots = onCastBallots,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // State 3: Launch Candidacy
            else -> {
                RunForOfficeSetupCard(
                    character = character,
                    politicsEngine = politicsEngine,
                    onStartCampaign = onStartCampaign,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/**
 * Visual 5-Stage Campaign-to-Office Milestone Banner
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PoliticalTrajectoryFlowBanner(
    activeStepIndex: Int,
    modifier: Modifier = Modifier
) {
    val steps = listOf(
        stringResource(R.string.flow_step_candidacy),
        stringResource(R.string.flow_step_campaign),
        stringResource(R.string.flow_step_election),
        stringResource(R.string.flow_step_in_office),
        stringResource(R.string.flow_step_legacy)
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaishaKitTheme.tokens.pastels.azure.container,
        border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.azure.border)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                steps.forEachIndexed { index, stepName ->
                    val isCompleted = index < activeStepIndex
                    val isCurrent = index == activeStepIndex

                    val nodeBg = when {
                        isCurrent -> MaishaKitTheme.tokens.warning.accent
                        isCompleted -> TealPrimary
                        else -> MaishaKitTheme.tokens.hairline
                    }
                    val textColor = when {
                        isCurrent || isCompleted -> MaishaKitTheme.tokens.surface
                        else -> MaishaKitTheme.tokens.inkTertiary
                    }

                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(nodeBg)
                            .then(
                                if (isCurrent) Modifier.border(2.dp, MaishaKitTheme.tokens.inkPrimary, CircleShape) else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                    }

                    if (index < steps.lastIndex) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .padding(horizontal = 2.dp)
                                .background(
                                    if (index < activeStepIndex) TealPrimary else MaishaKitTheme.tokens.hairline
                                )
                        )
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = steps.getOrElse(activeStepIndex) { "" },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaishaKitTheme.tokens.warning.accent
                )
                Text(
                    text = "Stage ${activeStepIndex + 1} of 5",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaishaKitTheme.tokens.inkTertiary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OfficeholderDashboard(
    character: Character,
    office: PoliticalOffice,
    onStateAddress: () -> Unit,
    onSignatureReform: (CampaignAgenda) -> Unit,
    onHandleScandal: (Boolean) -> Unit,
    onResignOffice: () -> Unit,
    onPassTaxPolicy: (TaxPolicyType) -> Unit,
    modifier: Modifier = Modifier
) {
    val politics = character.politics
    var showScandalDialog by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.pastels.honey.container),
        border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.honey.border)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            FadingCardArtwork(
                drawableName = "img_achievement_career",
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(width = 128.dp, height = 96.dp),
                maxAlpha = if (MaishaKitTheme.tokens.isDark) 0.06f else 0.18f,
                scale = 1.15f
            )
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            // Header: Official Seal & Office Title
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.GovernmentSeal,
                            contentDescription = null,
                            tint = MaishaKitTheme.tokens.warning.accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = politicalOfficeLabel(office),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaishaKitTheme.tokens.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.label_term_year_progress,
                                (politics.yearsInOffice + 1).coerceIn(1, 4)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaishaKitTheme.tokens.inkTertiary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaishaKitTheme.tokens.canvas,
                    border = BorderStroke(1.dp, MaishaKitTheme.tokens.hairline)
                ) {
                    Text(
                        text = "${politics.termYearsLeft} yrs left (Term ${politics.termsServed + 1})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaishaKitTheme.tokens.inkSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 4-Year Term Stepper
            TermCountdownStepper(
                yearsInOffice = politics.yearsInOffice,
                modifier = Modifier.fillMaxWidth()
            )

            // Public Approval Metric & Standing Status
            val approvalRating = politics.approvalRating
            val standingLabel = when {
                approvalRating >= 70 -> stringResource(R.string.label_approval_high_standing)
                approvalRating >= 50 -> stringResource(R.string.label_approval_majority)
                approvalRating >= 35 -> stringResource(R.string.label_approval_minority)
                else -> stringResource(R.string.label_approval_impeachment_hazard)
            }
            val standingColor = when {
                approvalRating >= 70 -> MaishaKitTheme.tokens.positive.accent
                approvalRating >= 50 -> TealPrimary
                approvalRating >= 35 -> MaishaKitTheme.tokens.warning.accent
                else -> MaishaKitTheme.tokens.danger.accent
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Public Approval: $approvalRating%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = standingColor
                    )
                    Text(
                        text = standingLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = standingColor
                    )
                }
                LinearProgressIndicator(
                    progress = { approvalRating / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = standingColor,
                    trackColor = MaishaKitTheme.tokens.hairline
                )
            }

            // Scandal Meter & Controversy Alert
            if (politics.scandalHeat > 0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaishaKitTheme.tokens.danger.accent.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, MaishaKitTheme.tokens.danger.accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${stringResource(R.string.label_scandal_alert)}: ${politics.scandalHeat}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaishaKitTheme.tokens.danger.accent
                            )
                            Text(
                                text = stringResource(R.string.desc_scandal_drag),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaishaKitTheme.tokens.inkTertiary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { showScandalDialog = true },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaishaKitTheme.tokens.danger.accent)
                        ) {
                            Text(stringResource(R.string.btn_handle_scandal), color = MaishaKitTheme.tokens.danger.accent)
                        }
                    }
                }
            }

            // Action Done Notice
            if (politics.politicalActionDoneThisYear) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaishaKitTheme.tokens.canvas,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.msg_campaign_action_done),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaishaKitTheme.tokens.inkTertiary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Executive Actions & Platform Reforms
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // State Address
                Button(
                    onClick = onStateAddress,
                    enabled = !politics.politicalActionDoneThisYear,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) {
                    Icon(AppIcons.Megaphone, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_state_address))
                }

                // Signature Reform
                OutlinedButton(
                    onClick = { onSignatureReform(politics.campaignAgenda) },
                    enabled = !politics.politicalActionDoneThisYear,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, TealPrimary)
                ) {
                    Icon(AppIcons.Smarts, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_signature_reform), color = TealPrimary)
                }

                // Tax Relief Policy
                OutlinedButton(
                    onClick = { onPassTaxPolicy(TaxPolicyType.TAX_CUTS) },
                    enabled = politics.activeTaxPolicy != TaxPolicyType.TAX_CUTS,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaishaKitTheme.tokens.warning.accent)
                ) {
                    Icon(AppIcons.Money, contentDescription = null, tint = MaishaKitTheme.tokens.warning.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tax Relief", color = MaishaKitTheme.tokens.warning.accent)
                }

                // Resign Office
                OutlinedButton(
                    onClick = onResignOffice,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaishaKitTheme.tokens.danger.accent)
                ) {
                    Text(stringResource(R.string.btn_resign_office), color = MaishaKitTheme.tokens.danger.accent)
                }
            }
            }
        }
    }

    if (showScandalDialog) {
        AlertDialog(
            onDismissRequest = { showScandalDialog = false },
            title = { Text(stringResource(R.string.btn_handle_scandal)) },
            text = { Text("Controversy is mounting. Choose how to handle the political fallout:") },
            confirmButton = {
                Button(
                    onClick = {
                        onHandleScandal(false)
                        showScandalDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) {
                    Text(stringResource(R.string.dialog_scandal_inquiry_title))
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        onHandleScandal(true)
                        showScandalDialog = false
                    }
                ) {
                    Text(stringResource(R.string.dialog_scandal_coverup_title))
                }
            }
        )
    }
}

/**
 * 4-Year Term Stepper showing progression from Year 1 to Election
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TermCountdownStepper(
    yearsInOffice: Int,
    modifier: Modifier = Modifier
) {
    val termYears = listOf("Yr 1", "Yr 2", "Yr 3", "Yr 4 (Election)")
    val currentTermYear = yearsInOffice.coerceIn(0, 3)

    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaishaKitTheme.tokens.canvas)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        termYears.forEachIndexed { idx, label ->
            val isActive = idx == currentTermYear
            val isPassed = idx < currentTermYear

            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    isActive -> MaishaKitTheme.tokens.warning.accent
                    isPassed -> TealPrimary
                    else -> MaishaKitTheme.tokens.inkTertiary
                }
            )
            if (idx < termYears.lastIndex) {
                Text(
                    text = "•",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaishaKitTheme.tokens.hairline
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveCampaignDashboard(
    character: Character,
    targetOffice: PoliticalOffice,
    politicsEngine: PoliticsEngine,
    onHoldRally: () -> Unit,
    onFundraise: () -> Unit,
    onCastBallots: () -> Unit,
    modifier: Modifier = Modifier
) {
    val politics = character.politics
    val countryCode = character.countryCode

    val winOdds = (politicsEngine.campaignWinChance(character, targetOffice, politics.campaignFunds) * 100)
        .roundToInt()
        .coerceIn(5, 95)

    val voterSupport = politics.voterSupport
    val pollingStatusText = when {
        voterSupport >= 55 -> stringResource(R.string.label_polling_lead_comfortable)
        voterSupport >= 50 -> stringResource(R.string.label_polling_lead_slight)
        voterSupport >= 40 -> stringResource(R.string.label_polling_deficit_narrow)
        else -> stringResource(R.string.label_polling_deficit_large)
    }
    val pollingStatusColor = when {
        voterSupport >= 50 -> MaishaKitTheme.tokens.positive.accent
        voterSupport >= 40 -> MaishaKitTheme.tokens.warning.accent
        else -> MaishaKitTheme.tokens.danger.accent
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.pastels.honey.container),
        border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.honey.border)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            FadingCardArtwork(
                drawableName = "img_achievement_career",
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(width = 128.dp, height = 96.dp),
                maxAlpha = if (MaishaKitTheme.tokens.isDark) 0.06f else 0.18f,
                scale = 1.15f
            )
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            // Campaign Header
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(TealPrimary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Megaphone,
                            contentDescription = null,
                            tint = TealPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Campaign for ${politicalOfficeLabel(targetOffice)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaishaKitTheme.tokens.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = agendaLabelText(politics.campaignAgenda),
                            style = MaterialTheme.typography.labelSmall,
                            color = TealPrimary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaishaKitTheme.tokens.canvas,
                    border = BorderStroke(1.dp, MaishaKitTheme.tokens.hairline)
                ) {
                    Text(
                        text = "War Chest: ${formatMoney(politics.campaignFunds, countryCode)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaishaKitTheme.tokens.inkPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Polling Support Meter & 50% Victory Line Marker
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${stringResource(R.string.label_voter_support)}: $voterSupport% ($pollingStatusText)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = pollingStatusColor
                    )
                    Text(
                        text = stringResource(R.string.format_win_probability, winOdds),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = TealPrimary
                    )
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    LinearProgressIndicator(
                        progress = { voterSupport / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = pollingStatusColor,
                        trackColor = MaishaKitTheme.tokens.hairline
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "0%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaishaKitTheme.tokens.inkTertiary
                    )
                    Text(
                        text = stringResource(R.string.label_win_threshold),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaishaKitTheme.tokens.warning.accent
                    )
                    Text(
                        text = "100%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaishaKitTheme.tokens.inkTertiary
                    )
                }
            }

            // Status notice if political action done this year
            if (politics.politicalActionDoneThisYear) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaishaKitTheme.tokens.canvas,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.msg_campaign_action_done),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaishaKitTheme.tokens.inkTertiary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Campaign Action Buttons
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Host Public Rally
                Button(
                    onClick = onHoldRally,
                    enabled = !politics.politicalActionDoneThisYear,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) {
                    Icon(AppIcons.Megaphone, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_campaign_rally))
                }

                // Fundraise Donors
                OutlinedButton(
                    onClick = onFundraise,
                    enabled = !politics.politicalActionDoneThisYear,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaishaKitTheme.tokens.warning.accent)
                ) {
                    Icon(AppIcons.Money, contentDescription = null, tint = MaishaKitTheme.tokens.warning.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_fundraise_donors), color = MaishaKitTheme.tokens.warning.accent)
                }

                // Election Day
                Button(
                    onClick = onCastBallots,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaishaKitTheme.tokens.positive.accent)
                ) {
                    Icon(AppIcons.VoteBallot, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_cast_ballots))
                }
            }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RunForOfficeSetupCard(
    character: Character,
    politicsEngine: PoliticsEngine,
    onStartCampaign: (PoliticalOffice, CampaignAgenda, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedOffice by remember { mutableStateOf(PoliticalOffice.MAYOR) }
    var selectedAgenda by remember { mutableStateOf(CampaignAgenda.INFRASTRUCTURE) }

    val minInvest = politicsEngine.minCampaignInvestment(selectedOffice, character.countryCode)
    val eligible = politicsEngine.canRunForOffice(character, selectedOffice)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.pastels.teal.container),
        border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.teal.border)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            FadingCardArtwork(
                drawableName = "img_onboarding_world",
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(width = 124.dp, height = 92.dp),
                maxAlpha = if (MaishaKitTheme.tokens.isDark) 0.06f else 0.16f,
                scale = 1.12f
            )
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            Text(
                text = stringResource(R.string.label_run_office_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaishaKitTheme.tokens.inkPrimary
            )
            Text(
                text = stringResource(R.string.desc_run_office_sub),
                style = MaterialTheme.typography.bodySmall,
                color = MaishaKitTheme.tokens.inkTertiary
            )

            // Select Target Office
            Text(
                text = "Target Office:",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaishaKitTheme.tokens.inkSecondary
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PoliticalOffice.entries.forEach { office ->
                    FilterChip(
                        selected = selectedOffice == office,
                        onClick = { selectedOffice = office },
                        label = { Text(politicalOfficeLabel(office)) }
                    )
                }
            }

            // Select Agenda Platform
            Text(
                text = "Platform Agenda:",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaishaKitTheme.tokens.inkSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CampaignAgenda.entries.forEach { agenda ->
                    FilterChip(
                        selected = selectedAgenda == agenda,
                        onClick = { selectedAgenda = agenda },
                        label = { Text(agendaLabelText(agenda)) }
                    )
                }
            }

            // Investment & Launch Action
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.align(Alignment.CenterVertically)) {
                    Text(
                        text = stringResource(R.string.label_campaign_fee),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaishaKitTheme.tokens.inkTertiary
                    )
                    Text(
                        text = formatMoney(minInvest, character.countryCode),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaishaKitTheme.tokens.inkPrimary
                    )
                }

                Button(
                    onClick = { onStartCampaign(selectedOffice, selectedAgenda, minInvest) },
                    enabled = eligible && character.stats.money >= minInvest,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) {
                    Icon(AppIcons.Megaphone, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_file_candidacy))
                }
            }

            if (!eligible) {
                Text(
                    text = stringResource(R.string.hint_run_office_reqs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaishaKitTheme.tokens.danger.accent
                )
            }
            }
        }
    }
}

@Composable
fun politicalOfficeLabel(office: PoliticalOffice): String = when (office) {
    PoliticalOffice.MAYOR -> stringResource(R.string.office_mayor)
    PoliticalOffice.GOVERNOR -> stringResource(R.string.office_governor)
    PoliticalOffice.PRESIDENT -> stringResource(R.string.office_president)
}

@Composable
fun agendaLabelText(agenda: CampaignAgenda): String = when (agenda) {
    CampaignAgenda.INFRASTRUCTURE -> stringResource(R.string.agenda_infrastructure)
    CampaignAgenda.EDUCATION -> stringResource(R.string.agenda_education)
    CampaignAgenda.HEALTHCARE -> stringResource(R.string.agenda_healthcare)
    CampaignAgenda.TAX_RELIEF -> stringResource(R.string.agenda_tax_relief)
    CampaignAgenda.ANTI_CORRUPTION -> stringResource(R.string.agenda_anti_corruption)
}
