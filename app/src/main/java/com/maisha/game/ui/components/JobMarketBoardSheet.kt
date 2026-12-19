package com.maisha.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.DefaultCareerGraphCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.JobPool
import com.maisha.game.data.model.ApplicationStage
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.ResignationMode
import com.maisha.game.domain.NegotiationTactics
import com.maisha.game.domain.career.JobMarketEngine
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
 * Prompt 49 Job Market Board sheet:
 * - Tab 0: Industry Hiring Heat bars & apply (max 5 open, referral toggle)
 * - Tab 1: Multi-stage Application tracker & Panel Interview launch
 * - Tab 2: Offer comparison (total comp, benefits, culture radar, commute, notice) + Negotiation + Counter-Offers
 * - Tab 3: Network Contacts (decay/reconnect) & Chronological CV Timeline + Notice Resignation
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun JobMarketBoardSheet(
    character: Character,
    onSubmitApplication: (String, String?) -> Unit,
    onNegotiateOffer: (String, NegotiationTactics, Int) -> Unit,
    onAcceptOffer: (String, ResignationMode) -> Unit,
    onResolveCounterOffer: (Boolean, ResignationMode) -> Unit,
    onResignWithNotice: (ResignationMode) -> Unit,
    onReconnectContact: (String) -> Unit,
    onLaunchPanelInterview: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    var selectedTab by remember { mutableIntStateOf(0) }
    var activeComparisonOfferId by remember { mutableStateOf<String?>(null) }
    val openAppsCount = character.career.openApplications.count {
        it.stage in setOf(ApplicationStage.APPLIED, ApplicationStage.SCREENED, ApplicationStage.INTERVIEW)
    }
    val marketState = remember(character.career.marketState, character.economicState, character.countryCode) {
        if (character.career.marketState.byIndustry.isEmpty()) {
            JobMarketEngine.refreshMarketState(character).career.marketState
        } else {
            character.career.marketState
        }
    }

    SheetScaffold(
        title = stringResource(R.string.market_sheet_title),
        subtitle = stringResource(R.string.market_sheet_subtitle),
        leadingIcon = AppIcons.Career,
        tone = Tone.BRAND,
        context = MaishaContext.CAREER,
        onDismiss = onDismiss
    ) {
        // Reputation, Reliability & Cooldown strip
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StatusPill(
                label = stringResource(R.string.market_reliability_fmt, character.career.reliabilityScore),
                tone = if (character.career.reliabilityScore >= 65) Tone.POSITIVE else Tone.WARNING
            )
            StatusPill(
                label = stringResource(R.string.market_references_fmt, character.career.referenceStrength),
                tone = if (character.career.referenceStrength >= 60) Tone.INFO else Tone.DANGER
            )
            if (character.career.jobHopCooldownYears > 0) {
                StatusPill(
                    label = "Cooldown: ${character.career.jobHopCooldownYears}y",
                    tone = Tone.DANGER
                )
            }
        }

        // Section switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val tabs = listOf(
                stringResource(R.string.market_tab_heat),
                stringResource(R.string.market_tab_apps, openAppsCount),
                stringResource(R.string.market_tab_offers, character.career.pendingOffers.size),
                stringResource(R.string.market_tab_cv)
            )
            tabs.forEachIndexed { idx, label ->
                FilterChip(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    label = {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        when (selectedTab) {
            0 -> {
                // Industry Heat bars
                Text(
                    text = "Industry Hiring Heat (${character.countryCode})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                DefaultCareerGraphCatalog.allIndustries().take(6).forEach { ind ->
                    val heat = marketState.byIndustry[ind.id]
                    val heatVal = heat?.hiringHeat ?: 55
                    val wageIdx = heat?.wageIndex ?: 1.0f
                    val heatTone = when {
                        heatVal >= 68 -> Tone.POSITIVE
                        heatVal >= 45 -> Tone.INFO
                        else -> Tone.WARNING
                    }
                    val heatColors = tokens.resolve(heatTone)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = ind.defaultTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$heatVal% · Wage ${"%.2f".format(wageIdx)}x",
                                style = TabularFigures.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = heatColors.accent
                                )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(tokens.surfaceSunken)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((heatVal / 100f).coerceIn(0.05f, 1f))
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(heatColors.accent)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Open Roles (Up to 5 Open Applications)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )

                val bestContact = character.career.networkContacts.maxByOrNull { it.strength }
                val countryJobs = JobPool.getJobsForCountry(character.countryCode).take(8)
                countryJobs.forEach { job ->
                    val scaledPay = EconomyScaler.scaleAmount(job.baseSalary, character.countryCode)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.surface,
                        border = BorderStroke(1.dp, tokens.hairline),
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = job.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${formatMoney(scaledPay, character.countryCode)}/yr · Lvl ${job.level}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.inkSecondary
                                    )
                                }
                                LedgeButton(
                                    text = stringResource(R.string.market_apply_btn),
                                    onClick = { onSubmitApplication(job.id, null) },
                                    enabled = openAppsCount < JobMarketEngine.MAX_OPEN_APPLICATIONS &&
                                        character.career.jobHopCooldownYears == 0,
                                    variant = LedgeButtonVariant.PRIMARY,
                                    tone = Tone.BRAND,
                                    size = LedgeButtonSize.SMALL
                                )
                            }
                            if (bestContact != null && bestContact.strength >= 40) {
                                LedgeButton(
                                    text = stringResource(R.string.market_apply_referral_fmt, bestContact.name),
                                    onClick = { onSubmitApplication(job.id, bestContact.id) },
                                    enabled = openAppsCount < JobMarketEngine.MAX_OPEN_APPLICATIONS &&
                                        character.career.jobHopCooldownYears == 0,
                                    variant = LedgeButtonVariant.SECONDARY,
                                    tone = Tone.POSITIVE,
                                    size = LedgeButtonSize.SMALL,
                                    fillMaxWidth = true
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                if (character.career.openApplications.isEmpty()) {
                    InlineBanner(
                        message = "No active job applications yet. Switch to Market to apply.",
                        severity = BannerSeverity.INFO
                    )
                } else {
                    character.career.openApplications.reversed().forEach { app ->
                        LedgeCard(
                            variant = LedgeCardVariant.TINTED,
                            tone = when (app.stage) {
                                ApplicationStage.OFFER -> Tone.POSITIVE
                                ApplicationStage.INTERVIEW -> Tone.INFO
                                ApplicationStage.REJECTED -> Tone.DANGER
                                else -> Tone.NEUTRAL
                            },
                            hasLedge = false,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.jobTitle,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.inkPrimary
                                        )
                                        Text(
                                            text = "${app.employer.name} · ${formatMoney(app.offeredBaseSalary, character.countryCode)}/yr",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.inkSecondary
                                        )
                                    }
                                    StatusPill(
                                        label = app.stage.name,
                                        tone = when (app.stage) {
                                            ApplicationStage.OFFER -> Tone.POSITIVE
                                            ApplicationStage.INTERVIEW -> Tone.INFO
                                            ApplicationStage.REJECTED -> Tone.DANGER
                                            else -> Tone.WARM
                                        }
                                    )
                                }
                                app.failureReason?.let { reason ->
                                    Text(
                                        text = reason,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.danger.accent
                                    )
                                }
                                if (app.stage == ApplicationStage.INTERVIEW) {
                                    LedgeButton(
                                        text = stringResource(R.string.market_start_panel_btn),
                                        onClick = {
                                            onDismiss()
                                            onLaunchPanelInterview(app.id)
                                        },
                                        variant = LedgeButtonVariant.PRIMARY,
                                        tone = Tone.INFO,
                                        size = LedgeButtonSize.SMALL,
                                        fillMaxWidth = true
                                    )
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                character.career.activeCounterOffer?.let { counter ->
                    LedgeCard(
                        variant = LedgeCardVariant.RAISED,
                        tone = Tone.WARM,
                        hasLedge = true,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(
                                    R.string.market_counter_banner_fmt,
                                    counter.employerName,
                                    formatMoney(counter.matchingSalary, character.countryCode)
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.inkPrimary
                            )
                            counter.titleBump?.let { newTitle ->
                                Text(
                                    text = "Includes promotion to $newTitle (+${counter.matchingBonusPct}% bonus)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.inkSecondary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LedgeButton(
                                    text = stringResource(R.string.market_accept_counter_btn),
                                    onClick = { onResolveCounterOffer(true, ResignationMode.AMICABLE_NOTICE) },
                                    variant = LedgeButtonVariant.PRIMARY,
                                    tone = Tone.POSITIVE,
                                    size = LedgeButtonSize.SMALL,
                                    modifier = Modifier.weight(1f)
                                )
                                LedgeButton(
                                    text = stringResource(R.string.market_decline_counter_btn),
                                    onClick = { onResolveCounterOffer(false, ResignationMode.AMICABLE_NOTICE) },
                                    variant = LedgeButtonVariant.SECONDARY,
                                    tone = Tone.NEUTRAL,
                                    size = LedgeButtonSize.SMALL,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                if (character.career.pendingOffers.isEmpty()) {
                    InlineBanner(
                        message = "No formal job offers waiting right now. Advance a year or complete interviews to convert applications into offers.",
                        severity = BannerSeverity.INFO
                    )
                } else {
                    var selectedAskPct by remember { mutableIntStateOf(10) }
                    character.career.pendingOffers.forEach { offer ->
                        LedgeCard(
                            variant = LedgeCardVariant.RAISED,
                            tone = Tone.POSITIVE,
                            hasLedge = true,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = offer.jobTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.inkPrimary
                                        )
                                        Text(
                                            text = "${formatMoney(offer.baseSalary, character.countryCode)}/yr · +${offer.bonusPct}% bonus · +${formatMoney(offer.estimatedBenefitsCash, character.countryCode)} benefits",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.positive.accent,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    StatusPill(
                                        label = "${offer.noticeWeeksRequired}w notice",
                                        tone = Tone.INFO
                                    )
                                }

                                Text(
                                    text = "${offer.commuteSummary} · Flexibility ${offer.employerFlexibility}/22",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.inkSecondary
                                )

                                EmployerProfileCard(
                                    employer = offer.employer,
                                    countryCode = character.countryCode,
                                    compact = true
                                )

                                if (!offer.negotiated) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(5, 10, 15).forEach { pct ->
                                            FilterChip(
                                                selected = selectedAskPct == pct,
                                                onClick = { selectedAskPct = pct },
                                                label = { Text("+$pct%", fontSize = 11.sp) }
                                            )
                                        }
                                        LedgeButton(
                                            text = stringResource(R.string.market_negotiate_btn, selectedAskPct),
                                            onClick = {
                                                onNegotiateOffer(offer.id, NegotiationTactics.VALUE_METRICS, selectedAskPct)
                                            },
                                            variant = LedgeButtonVariant.SECONDARY,
                                            tone = Tone.BRAND,
                                            size = LedgeButtonSize.SMALL,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                LedgeButton(
                                    text = stringResource(R.string.market_compare_offer_btn),
                                    onClick = { activeComparisonOfferId = offer.id },
                                    variant = LedgeButtonVariant.SECONDARY,
                                    tone = Tone.INFO,
                                    size = LedgeButtonSize.SMALL,
                                    fillMaxWidth = true
                                )

                                LedgeButton(
                                    text = stringResource(R.string.market_accept_offer_btn),
                                    onClick = { onAcceptOffer(offer.id, ResignationMode.AMICABLE_NOTICE) },
                                    variant = LedgeButtonVariant.PRIMARY,
                                    tone = Tone.POSITIVE,
                                    size = LedgeButtonSize.MEDIUM,
                                    fillMaxWidth = true
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                // Network & CV Timeline
                if (character.career.currentJob != null) {
                    val noticeWeeks = JobMarketEngine.noticeWeeksForCountry(
                        character.countryCode,
                        character.career.currentJob.level
                    )
                    LedgeButton(
                        text = "${stringResource(R.string.market_resign_notice_btn)} ($noticeWeeks wks)",
                        onClick = { onResignWithNotice(ResignationMode.AMICABLE_NOTICE) },
                        variant = LedgeButtonVariant.SECONDARY,
                        tone = Tone.WARNING,
                        size = LedgeButtonSize.SMALL,
                        fillMaxWidth = true
                    )
                }

                Text(
                    text = "Professional Network (${character.career.networkContacts.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                if (character.career.networkContacts.isEmpty()) {
                    InlineBanner(
                        message = "Build relationships with colleagues and mentors to unlock referrals and headhunter offers.",
                        severity = BannerSeverity.INFO
                    )
                } else {
                    character.career.networkContacts.forEach { contact ->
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
                                        text = contact.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.inkPrimary
                                    )
                                    Text(
                                        text = "${contact.roleTitle} · ${contact.employerName} (${contact.strength}%)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                LedgeButton(
                                    text = stringResource(R.string.market_reconnect_btn),
                                    onClick = { onReconnectContact(contact.id) },
                                    variant = LedgeButtonVariant.SECONDARY,
                                    size = LedgeButtonSize.SMALL
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Curriculum Vitae (CV Timeline)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                CareerTimelineSection(character = character)
            }
        }
    }

    val compareOffer = activeComparisonOfferId?.let { targetId ->
        character.career.pendingOffers.firstOrNull { it.id == targetId }
    }
    if (compareOffer != null) {
        OfferComparisonSceneModal(
            character = character,
            offer = compareOffer,
            onNegotiateOffer = onNegotiateOffer,
            onAcceptOffer = onAcceptOffer,
            onDismiss = { activeComparisonOfferId = null }
        )
    }
}
