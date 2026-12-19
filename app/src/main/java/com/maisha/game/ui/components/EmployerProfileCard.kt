package com.maisha.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.BonusStyle
import com.maisha.game.data.model.CompanyCulture
import com.maisha.game.data.model.EmployerProfile
import com.maisha.game.data.model.EmployerSizeBand
import com.maisha.game.data.model.HealthCoverTier
import com.maisha.game.data.model.RemotePolicy
import com.maisha.game.ui.kit.BannerSeverity
import com.maisha.game.ui.kit.InlineBanner
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Prompt 47 Employer Card:
 * Displays employer name, city & tenure, size band badge, financial health meter & reputation,
 * a 6-axis hexagonal Canvas culture radar, and country-scaled benefits chips.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmployerProfileCard(
    employer: EmployerProfile,
    countryCode: String,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val healthTone = when {
        employer.isBankrupt || employer.financialHealth < 35 -> Tone.DANGER
        employer.financialHealth < 55 -> Tone.WARNING
        else -> Tone.POSITIVE
    }
    val healthColors = tokens.resolve(healthTone)

    val cardVariant = if (compact) LedgeCardVariant.TINTED else LedgeCardVariant.RAISED
    val cardTone = when {
        employer.isBankrupt -> Tone.DANGER
        employer.hiringFrozen -> Tone.WARNING
        else -> Tone.NEUTRAL
    }

    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = cardVariant,
        tone = cardTone,
        hasLedge = !compact,
        cornerRadius = if (compact) 12.dp else 16.dp,
        contentPadding = PaddingValues(if (compact) 10.dp else 14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            // Header: Employer name + city/age + Size badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = employer.name,
                        style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(
                            R.string.employer_city_age_fmt,
                            employer.city,
                            employer.ageYears
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.size(8.dp))
                StatusPill(
                    label = sizeBandLabel(employer.sizeBand),
                    tone = if (employer.sizeBand == EmployerSizeBand.PUBLIC_BODY) Tone.INFO else Tone.BRAND
                )
            }

            // Status pills when bankrupt / frozen / IPO / acquired
            if (employer.isBankrupt || employer.hiringFrozen || employer.ipoCompleted || employer.acquiredByName != null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (employer.isBankrupt) {
                        StatusPill(label = stringResource(R.string.employer_status_bankrupt), tone = Tone.DANGER)
                    } else if (employer.hiringFrozen) {
                        StatusPill(label = stringResource(R.string.employer_status_freeze), tone = Tone.WARNING)
                    }
                    if (employer.ipoCompleted) {
                        StatusPill(label = stringResource(R.string.employer_status_ipo), tone = Tone.POSITIVE)
                    }
                    employer.acquiredByName?.let { acquirer ->
                        StatusPill(
                            label = stringResource(R.string.employer_status_acquired_fmt, acquirer),
                            tone = Tone.WARM
                        )
                    }
                }
            }

            // Financial Health meter + Reputation
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.employer_health_label_fmt, employer.financialHealth),
                        style = TabularFigures.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = healthColors.accent
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.employer_reputation_fmt, employer.reputation),
                        style = TabularFigures.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = tokens.inkSecondary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(tokens.surfaceSunken)
                        .border(BorderStroke(0.5.dp, tokens.hairline), RoundedCornerShape(99.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((employer.financialHealth.coerceIn(0, 100) / 100f).coerceAtLeast(0.03f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(99.dp))
                            .background(healthColors.accent)
                    )
                }
            }

            // 6-Axis Culture Radar + Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CultureRadarChart(
                    culture = employer.culture,
                    size = if (compact) 112.dp else 142.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = stringResource(R.string.employer_culture_header),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    employer.culture.axisValues().forEach { (axisName, value) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = axisName,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$value",
                                style = TabularFigures.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        value >= 72 -> tokens.positive.accent
                                        value <= 38 -> tokens.danger.accent
                                        else -> tokens.inkPrimary
                                    }
                                )
                            )
                        }
                    }
                }
            }

            // Benefits package chips
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.employer_benefits_header),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val b = employer.benefits
                    StatusPill(
                        label = stringResource(R.string.employer_benefit_health_fmt, healthCoverLabel(b.healthCover)),
                        tone = if (b.healthCover == HealthCoverTier.COMPREHENSIVE) Tone.POSITIVE else Tone.NEUTRAL
                    )
                    StatusPill(
                        label = stringResource(R.string.employer_benefit_pension_fmt, b.pensionMatchPct),
                        tone = if (b.pensionMatchPct >= 7) Tone.POSITIVE else Tone.NEUTRAL
                    )
                    StatusPill(
                        label = stringResource(R.string.employer_benefit_leave_fmt, b.paidLeaveDays),
                        tone = Tone.NEUTRAL
                    )
                    StatusPill(
                        label = stringResource(R.string.employer_benefit_parental_fmt, b.parentalLeaveWeeks),
                        tone = Tone.NEUTRAL
                    )
                    StatusPill(
                        label = remotePolicyLabel(b.remotePolicy),
                        tone = if (b.remotePolicy == RemotePolicy.REMOTE) Tone.INFO else Tone.NEUTRAL
                    )
                    StatusPill(
                        label = bonusStyleLabel(b.bonusStyle),
                        tone = if (b.bonusStyle == BonusStyle.EQUITY_HEAVY) Tone.WARM else Tone.NEUTRAL
                    )
                    if (!compact) {
                        val housing = EconomyScaler.scaleAmount(b.housingAllowanceKenya, countryCode)
                        val transport = EconomyScaler.scaleAmount(b.transportAllowanceKenya, countryCode)
                        val meals = EconomyScaler.scaleAmount(b.mealAllowanceKenya, countryCode)
                        val training = EconomyScaler.scaleAmount(b.trainingBudgetKenya, countryCode)
                        if (housing > 0) {
                            StatusPill(
                                label = stringResource(R.string.employer_allowance_housing_fmt, formatMoney(housing, countryCode)),
                                tone = Tone.BRAND
                            )
                        }
                        if (transport > 0) {
                            StatusPill(
                                label = stringResource(R.string.employer_allowance_transport_fmt, formatMoney(transport, countryCode)),
                                tone = Tone.BRAND
                            )
                        }
                        if (meals > 0) {
                            StatusPill(
                                label = stringResource(R.string.employer_allowance_meals_fmt, formatMoney(meals, countryCode)),
                                tone = Tone.BRAND
                            )
                        }
                        if (training > 0) {
                            StatusPill(
                                label = stringResource(R.string.employer_allowance_training_fmt, formatMoney(training, countryCode)),
                                tone = Tone.INFO
                            )
                        }
                    }
                }
            }

            if (!compact) {
                employer.lastCorporateEventSummary?.let { summary ->
                    InlineBanner(
                        message = summary,
                        severity = if (employer.isBankrupt || employer.lastCorporateEvent?.name in setOf("SCANDAL", "RESTRUCTURING")) {
                            BannerSeverity.WARNING
                        } else {
                            BannerSeverity.INFO
                        }
                    )
                }
            }
        }
    }
}

/**
 * Six-axis hexagonal spider/radar chart rendering [CompanyCulture] cleanly in theme tokens.
 */
@Composable
fun CultureRadarChart(
    culture: CompanyCulture,
    size: Dp = 140.dp,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val gridColor = tokens.hairline
    val axisColor = tokens.inkTertiary.copy(alpha = 0.45f)
    val fillColor = tokens.brand.accent.copy(alpha = 0.24f)
    val strokeColor = tokens.brand.accent
    val axes = culture.axisValues()
    val cd = stringResource(
        R.string.employer_culture_radar_cd_fmt,
        culture.pay,
        culture.stability,
        culture.growth,
        culture.workLife,
        culture.ethics,
        culture.prestige
    )

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = cd }
    ) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = (minOf(this.size.width, this.size.height) / 2f) * 0.84f
        val count = axes.size

        // Concentric grid rings (33%, 66%, 100%)
        listOf(0.33f, 0.66f, 1.0f).forEach { factor ->
            val ringPath = Path()
            for (i in 0 until count) {
                val angle = -PI / 2.0 + (2.0 * PI * i / count)
                val x = center.x + (radius * factor * cos(angle)).toFloat()
                val y = center.y + (radius * factor * sin(angle)).toFloat()
                if (i == 0) ringPath.moveTo(x, y) else ringPath.lineTo(x, y)
            }
            ringPath.close()
            drawPath(
                path = ringPath,
                color = gridColor,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // Spokes
        for (i in 0 until count) {
            val angle = -PI / 2.0 + (2.0 * PI * i / count)
            val end = Offset(
                center.x + (radius * cos(angle)).toFloat(),
                center.y + (radius * sin(angle)).toFloat()
            )
            drawLine(color = axisColor, start = center, end = end, strokeWidth = 1.dp.toPx())
        }

        // Data polygon
        val dataPath = Path()
        val points = mutableListOf<Offset>()
        axes.forEachIndexed { i, (_, score) ->
            val factor = (score.coerceIn(0, 100) / 100f).coerceAtLeast(0.06f)
            val angle = -PI / 2.0 + (2.0 * PI * i / count)
            val pt = Offset(
                center.x + (radius * factor * cos(angle)).toFloat(),
                center.y + (radius * factor * sin(angle)).toFloat()
            )
            points.add(pt)
            if (i == 0) dataPath.moveTo(pt.x, pt.y) else dataPath.lineTo(pt.x, pt.y)
        }
        dataPath.close()

        drawPath(path = dataPath, color = fillColor)
        drawPath(
            path = dataPath,
            color = strokeColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        points.forEach { pt ->
            drawCircle(color = strokeColor, radius = 3.dp.toPx(), center = pt)
        }
    }
}

@Composable
private fun sizeBandLabel(band: EmployerSizeBand): String = when (band) {
    EmployerSizeBand.MICRO -> stringResource(R.string.employer_size_micro)
    EmployerSizeBand.SMALL -> stringResource(R.string.employer_size_small)
    EmployerSizeBand.MEDIUM -> stringResource(R.string.employer_size_medium)
    EmployerSizeBand.LARGE -> stringResource(R.string.employer_size_large)
    EmployerSizeBand.MULTINATIONAL -> stringResource(R.string.employer_size_multinational)
    EmployerSizeBand.PUBLIC_BODY -> stringResource(R.string.employer_size_public)
}

@Composable
private fun healthCoverLabel(tier: HealthCoverTier): String = when (tier) {
    HealthCoverTier.NONE -> stringResource(R.string.employer_health_none)
    HealthCoverTier.BASIC -> stringResource(R.string.employer_health_basic)
    HealthCoverTier.STANDARD -> stringResource(R.string.employer_health_standard)
    HealthCoverTier.COMPREHENSIVE -> stringResource(R.string.employer_health_comp)
}

@Composable
private fun remotePolicyLabel(policy: RemotePolicy): String = when (policy) {
    RemotePolicy.ON_SITE -> stringResource(R.string.employer_remote_onsite)
    RemotePolicy.HYBRID -> stringResource(R.string.employer_remote_hybrid)
    RemotePolicy.REMOTE -> stringResource(R.string.employer_remote_full)
}

@Composable
private fun bonusStyleLabel(style: BonusStyle): String = when (style) {
    BonusStyle.NONE -> stringResource(R.string.employer_bonus_none)
    BonusStyle.FLAT_ANNUAL -> stringResource(R.string.employer_bonus_flat)
    BonusStyle.PERFORMANCE_TIED -> stringResource(R.string.employer_bonus_perf)
    BonusStyle.PROFIT_SHARE -> stringResource(R.string.employer_bonus_profit)
    BonusStyle.EQUITY_HEAVY -> stringResource(R.string.employer_bonus_equity)
}
