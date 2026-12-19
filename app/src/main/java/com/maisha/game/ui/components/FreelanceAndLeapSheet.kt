package com.maisha.game.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.BusinessIndustry
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.GigWorkType
import com.maisha.game.domain.BusinessEngine
import com.maisha.game.domain.FinanceEngine
import com.maisha.game.domain.career.FreelanceAndLeapEngine
import com.maisha.game.ui.kit.BannerSeverity
import com.maisha.game.ui.kit.InlineBanner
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
 * Self-Directed Consulting, Bridging Gigs, Voluntary Pension Top-ups, Startup "Leap" Runway
 * Calculator, and Intrapreneurship Spin-out sheet (Prompt 57).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FreelanceAndLeapSheet(
    character: Character,
    onEnterFreelance: () -> Unit,
    onWorkGigShift: (GigWorkType) -> Unit,
    onPitchClient: () -> Unit,
    onCollectReceivables: () -> Unit,
    onContributeVoluntaryPension: (Int) -> Unit,
    onTakeLeapToStartup: (String, BusinessIndustry, Int) -> Unit,
    onSpinOutIntrapreneur: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val freelance = character.career.freelanceState
    val businessEngine = remember { BusinessEngine(FinanceEngine()) }
    val tiers = remember(character.countryCode, character.stats.money, character.career.reputation) {
        businessEngine.investmentTiers(character)
    }
    val minTier = tiers.firstOrNull() ?: EconomyScaler.scaleAmount(150_000, character.countryCode)
    var startupName by remember { mutableStateOf("Kazi Venture Studio") }
    var selectedIndustry by remember { mutableStateOf(BusinessIndustry.TECH) }
    var selectedCapital by remember(minTier) { mutableIntStateOf(minTier) }
    val runway = remember(character.stats.money, selectedCapital, character.countryCode) {
        FreelanceAndLeapEngine.computeLeapRunway(character, selectedCapital)
    }
    val runwayTone = when (runway.riskTier) {
        "LOW RISK" -> Tone.POSITIVE
        "MODERATE RISK" -> Tone.WARM
        else -> Tone.DANGER
    }

    SheetScaffold(
        title = stringResource(R.string.freelance_sheet_title),
        subtitle = if (freelance.isFreelancing) {
            stringResource(
                R.string.freelance_subtitle_active_fmt,
                freelance.fieldLabel,
                freelance.clients.size,
                freelance.utilisationPct
            )
        } else {
            stringResource(R.string.freelance_subtitle_idle)
        },
        leadingIcon = AppIcons.Wealth,
        tone = if (freelance.isFreelancing) Tone.POSITIVE else Tone.BRAND,
        context = MaishaContext.CAREER,
        onDismiss = onDismiss
    ) {
        // 1. Freelance Consulting Board & Client Pipeline
        LedgeCard(
            variant = LedgeCardVariant.TINTED,
            tone = if (freelance.isFreelancing) Tone.POSITIVE else Tone.NEUTRAL,
            cornerRadius = 14.dp,
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.freelance_board_heading),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary
                    )
                    StatusPill(
                        label = if (freelance.isFreelancing) "ACTIVE (${freelance.utilisationPct}% UTIL)" else "INDEPENDENT TRACK",
                        tone = if (freelance.isFreelancing) Tone.POSITIVE else Tone.NEUTRAL
                    )
                }

                if (!freelance.isFreelancing) {
                    Text(
                        text = stringResource(R.string.freelance_enter_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                    LedgeButton(
                        text = stringResource(R.string.freelance_btn_enter),
                        onClick = onEnterFreelance,
                        variant = LedgeButtonVariant.PRIMARY,
                        tone = Tone.BRAND,
                        size = LedgeButtonSize.MEDIUM,
                        fillMaxWidth = true
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            label = "Day Rate ${formatMoney(freelance.dayRateScaled, character.countryCode)}",
                            tone = Tone.BRAND
                        )
                        StatusPill(
                            label = "Rep ${freelance.freelancerReputation}%",
                            tone = Tone.POSITIVE
                        )
                        StatusPill(
                            label = "Portfolio ${freelance.portfolioStrength}%",
                            tone = Tone.NEUTRAL
                        )
                    }

                    if (freelance.clients.isNotEmpty()) {
                        freelance.clients.forEach { client ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = client.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.inkPrimary
                                )
                                Text(
                                    text = "${formatMoney(client.monthlyRetainerScaled, character.countryCode)}/mo",
                                    style = TabularFigures,
                                    color = tokens.positive.accent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LedgeButton(
                            text = stringResource(R.string.freelance_btn_pitch),
                            onClick = onPitchClient,
                            variant = LedgeButtonVariant.PRIMARY,
                            tone = Tone.BRAND,
                            size = LedgeButtonSize.SMALL,
                            modifier = Modifier.weight(1f)
                        )
                        LedgeButton(
                            text = stringResource(
                                R.string.freelance_btn_collect_fmt,
                                formatMoney(freelance.pendingReceivablesScaled, character.countryCode)
                            ),
                            onClick = onCollectReceivables,
                            variant = LedgeButtonVariant.SECONDARY,
                            tone = Tone.POSITIVE,
                            size = LedgeButtonSize.SMALL,
                            enabled = freelance.pendingReceivablesScaled > 0,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 2. Voluntary Self-Employed Pension Contribution
        val smallPension = EconomyScaler.scaleAmount(60_000, character.countryCode)
        val largePension = EconomyScaler.scaleAmount(150_000, character.countryCode)
        LedgeCard(
            variant = LedgeCardVariant.FLAT,
            tone = Tone.NEUTRAL,
            hasLedge = false,
            cornerRadius = 14.dp,
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.freelance_pension_heading),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = formatMoney(character.career.accumulatedPensionPool, character.countryCode),
                        style = TabularFigures,
                        fontWeight = FontWeight.Bold,
                        color = tokens.brand.accent
                    )
                }
                Text(
                    text = stringResource(R.string.freelance_pension_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LedgeButton(
                        text = "+${formatMoney(smallPension, character.countryCode)}",
                        onClick = { onContributeVoluntaryPension(smallPension) },
                        variant = LedgeButtonVariant.SECONDARY,
                        tone = Tone.BRAND,
                        size = LedgeButtonSize.SMALL,
                        enabled = character.stats.money >= smallPension,
                        modifier = Modifier.weight(1f)
                    )
                    LedgeButton(
                        text = "+${formatMoney(largePension, character.countryCode)}",
                        onClick = { onContributeVoluntaryPension(largePension) },
                        variant = LedgeButtonVariant.SECONDARY,
                        tone = Tone.POSITIVE,
                        size = LedgeButtonSize.SMALL,
                        enabled = character.stats.money >= largePension,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. Bridging Gig Shifts (All 4 GigWorkTypes)
        Text(
            text = stringResource(R.string.freelance_gigs_heading),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.inkSecondary
        )
        Text(
            text = stringResource(R.string.freelance_gig_rating_fmt, freelance.gigRatingPct, freelance.completedGigsCount),
            style = MaterialTheme.typography.bodySmall,
            color = tokens.inkSecondary
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GigWorkType.entries.forEach { gig ->
                val estPayout = EconomyScaler.scaleAmount(gig.basePayoutKenya, character.countryCode)
                ActionCard(
                    icon = AppIcons.Career,
                    title = gig.title,
                    description = stringResource(
                        R.string.freelance_gig_shift_desc_fmt,
                        formatMoney(estPayout, character.countryCode)
                    ),
                    trailingBadge = "SHIFT",
                    onClick = { onWorkGigShift(gig) }
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // 4. The Leap: Cash Runway Calculator & Venture Spin-out
        Text(
            text = stringResource(R.string.leap_heading),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.inkSecondary
        )
        LedgeCard(
            variant = LedgeCardVariant.TINTED,
            tone = runwayTone,
            cornerRadius = 14.dp,
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.leap_runway_fmt, runway.runwayMonths),
                        style = TabularFigures,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.resolve(runwayTone).accent
                    )
                    StatusPill(label = runway.riskTier, tone = runwayTone)
                }

                InlineBanner(
                    message = runway.riskStatement,
                    severity = when (runwayTone) {
                        Tone.POSITIVE -> BannerSeverity.INFO
                        Tone.WARM -> BannerSeverity.WARNING
                        else -> BannerSeverity.ERROR
                    }
                )

                OutlinedTextField(
                    value = startupName,
                    onValueChange = { if (it.length <= 28) startupName = it },
                    label = { Text(stringResource(R.string.leap_startup_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BusinessIndustry.entries.forEach { industry ->
                        FilterChip(
                            selected = selectedIndustry == industry,
                            onClick = { selectedIndustry = industry },
                            label = { Text(industry.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tiers.forEach { tierCash ->
                        FilterChip(
                            selected = selectedCapital == tierCash,
                            onClick = { selectedCapital = tierCash },
                            label = { Text(formatMoney(tierCash, character.countryCode)) }
                        )
                    }
                }

                LedgeButton(
                    text = stringResource(
                        R.string.leap_btn_launch_fmt,
                        formatMoney(selectedCapital, character.countryCode)
                    ),
                    onClick = {
                        onTakeLeapToStartup(
                            startupName.ifBlank { "Independent Venture" },
                            selectedIndustry,
                            selectedCapital
                        )
                    },
                    variant = LedgeButtonVariant.PRIMARY,
                    tone = runwayTone,
                    size = LedgeButtonSize.MEDIUM,
                    enabled = character.stats.money >= selectedCapital,
                    fillMaxWidth = true
                )

                if (character.career.internalVentureSeeded) {
                    LedgeButton(
                        text = stringResource(R.string.leap_btn_spinout),
                        onClick = {
                            onSpinOutIntrapreneur(startupName.ifBlank { "Workplace Spin-Out" })
                        },
                        variant = LedgeButtonVariant.SECONDARY,
                        tone = Tone.POSITIVE,
                        size = LedgeButtonSize.MEDIUM,
                        fillMaxWidth = true
                    )
                }
            }
        }
    }
}
