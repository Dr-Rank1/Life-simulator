package com.maisha.game.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.model.Character
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.career.LateCareerAndLegacyEngine
import com.maisha.game.ui.illustrations.SceneMood
import com.maisha.game.ui.illustrations.SceneProp
import com.maisha.game.ui.illustrations.SceneSpec
import com.maisha.game.ui.illustrations.SceneTimeOfDay
import com.maisha.game.ui.illustrations.StorySceneComposedCanvas
import com.maisha.game.ui.illustrations.StorySceneSetting
import com.maisha.game.ui.illustrations.NpcSlotPlacement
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
import com.maisha.game.ui.theme.HeroScenePalettes
import com.maisha.game.ui.theme.MaishaContext
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney

/**
 * Interactive Country Retirement Planner, Phased Retirement, Late-Career Age-Bias Defense,
 * Post-Retirement Consulting, and Unretire Advisories (Prompt 58).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RetirementPlannerSheet(
    character: Character,
    onActivatePhasedRetirement: () -> Unit,
    onRetireGoldenHandshake: () -> Unit,
    onPostRetirementConsult: () -> Unit,
    onUnretire: () -> Unit,
    onContestAgeBiasRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val minTargetAge = maxOf(character.age, 55)
    var targetRetireAge by remember(minTargetAge) { mutableIntStateOf(maxOf(minTargetAge, 65)) }
    val projection = remember(character, targetRetireAge) {
        LateCareerAndLegacyEngine.projectRetirement(character, targetRetireAge)
    }
    val legacy = character.career.careerLegacy

    SheetScaffold(
        title = stringResource(R.string.retire_planner_title),
        subtitle = if (character.career.isRetired) {
            stringResource(R.string.retire_planner_subtitle_retired_fmt, formatMoney(character.career.pensionAmount, character.countryCode))
        } else {
            stringResource(R.string.retire_planner_subtitle_active_fmt, formatMoney(character.career.accumulatedPensionPool, character.countryCode))
        },
        leadingIcon = AppIcons.Career,
        tone = if (projection.hasGapWarning) Tone.WARM else Tone.POSITIVE,
        context = MaishaContext.CAREER,
        onDismiss = onDismiss
    ) {
        // 1. Target Retirement Age & Gap Warning Projection
        LedgeCard(
            variant = LedgeCardVariant.TINTED,
            tone = if (projection.hasGapWarning) Tone.WARM else Tone.POSITIVE,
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
                        text = stringResource(R.string.retire_target_age_fmt, targetRetireAge),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LedgeButton(
                            text = "-1y",
                            onClick = { if (targetRetireAge > minTargetAge) targetRetireAge-- },
                            variant = LedgeButtonVariant.SECONDARY,
                            tone = Tone.NEUTRAL,
                            size = LedgeButtonSize.SMALL,
                            enabled = targetRetireAge > minTargetAge
                        )
                        LedgeButton(
                            text = "+1y",
                            onClick = { if (targetRetireAge < 75) targetRetireAge++ },
                            variant = LedgeButtonVariant.SECONDARY,
                            tone = Tone.NEUTRAL,
                            size = LedgeButtonSize.SMALL,
                            enabled = targetRetireAge < 75
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        label = "Est. Pension ${formatMoney(projection.projectedAnnualPension, character.countryCode)}/yr",
                        tone = if (projection.hasGapWarning) Tone.WARM else Tone.POSITIVE
                    )
                    StatusPill(
                        label = "Living Cost ${formatMoney(projection.estimatedAnnualLivingCost, character.countryCode)}/yr",
                        tone = Tone.NEUTRAL
                    )
                    if (projection.earlyOrDelayAdjustmentPct != 0) {
                        val sign = if (projection.earlyOrDelayAdjustmentPct > 0) "+" else ""
                        StatusPill(
                            label = "$sign${projection.earlyOrDelayAdjustmentPct}% timing adj.",
                            tone = if (projection.earlyOrDelayAdjustmentPct > 0) Tone.POSITIVE else Tone.WARM
                        )
                    }
                }

                InlineBanner(
                    message = projection.note,
                    severity = if (projection.hasGapWarning) BannerSeverity.WARNING else BannerSeverity.INFO
                )
            }
        }

        // 2. Active-Career Transition Options (Age 50+, Phased 54+, Golden Handshake 60+)
        if (!character.career.isRetired && character.career.currentJob != null) {
            if (character.age >= 50) {
                ActionCard(
                    icon = AppIcons.Performance,
                    title = stringResource(R.string.retire_btn_age_bias),
                    description = stringResource(R.string.retire_desc_age_bias),
                    trailingBadge = "REFRESH",
                    accent = ActionCardAccent.GOLD,
                    onClick = onContestAgeBiasRefresh
                )
            }
            if (character.age >= 54) {
                ActionCard(
                    icon = AppIcons.Career,
                    title = stringResource(R.string.retire_btn_phased),
                    description = stringResource(R.string.retire_desc_phased),
                    enabled = !legacy.phasedRetirementActive,
                    trailingBadge = if (legacy.phasedRetirementActive) "ACTIVE" else "3-DAY",
                    onClick = onActivatePhasedRetirement
                )
            }
            if (character.age >= CareerEngine.MIN_RETIREMENT_AGE) {
                LedgeButton(
                    text = stringResource(R.string.retire_btn_golden_handshake),
                    onClick = onRetireGoldenHandshake,
                    variant = LedgeButtonVariant.PRIMARY,
                    tone = Tone.POSITIVE,
                    size = LedgeButtonSize.MEDIUM,
                    fillMaxWidth = true
                )
            }
        } else if (character.career.isRetired) {
            // 3. Post-Retirement Consulting & Unretiring
            ActionCard(
                icon = AppIcons.Wealth,
                title = stringResource(R.string.retire_btn_post_consult),
                description = stringResource(R.string.retire_desc_post_consult),
                trailingBadge = "ADVISORY",
                accent = ActionCardAccent.GOLD,
                onClick = onPostRetirementConsult
            )
            ActionCard(
                icon = AppIcons.Career,
                title = stringResource(R.string.retire_btn_unretire),
                description = stringResource(R.string.retire_desc_unretire),
                trailingBadge = "COMEBACK",
                onClick = onUnretire
            )
        }
    }
}

/**
 * Full-screen StoryScene Farewell & Golden Handshake Celebration Modal (Prompt 58).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoldenHandshakeFarewellModal(
    character: Character,
    onDismiss: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val legacy = character.career.careerLegacy
    val sceneSpec = remember(character.countryCode, character.age) {
        val flavor = CountryCatalog.flavorFor(character.countryCode)
        val season = HeroScenePalettes.seasonFor(character.countryCode, character.age)
        SceneSpec(
            setting = StorySceneSetting.COMMUNITY_HALL,
            timeOfDay = SceneTimeOfDay.DUSK,
            season = season,
            weather = HeroScenePalettes.weatherFor(character.countryCode, season, character.age, isHospitalOrInterior = true),
            props = listOf(SceneProp.COFFEE_MUG, SceneProp.MONEY_APP_PHONE),
            npcSlots = listOf(
                NpcSlotPlacement(side = 0, scale = 0.95f, variant = 1),
                NpcSlotPlacement(side = 1, scale = 1.0f, variant = 3)
            ),
            mood = SceneMood.WARM_JOY,
            countryCode = character.countryCode,
            category = StoryEventCategory.CAREER,
            moneyAppLabel = flavor.popularMoneyAppOrBank ?: "Bank",
            countryMotif = resolveCountryMotif(character.countryCode),
            variantSeed = character.age * 7 + character.career.promotionsEarned
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = tokens.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                ) {
                    StorySceneComposedCanvas(
                        spec = sceneSpec,
                        modifier = Modifier.fillMaxSize(),
                        resultZoom = true
                    )
                    StatusPill(
                        label = stringResource(R.string.retire_farewell_pill),
                        tone = Tone.POSITIVE,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.retire_farewell_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = stringResource(
                            R.string.retire_farewell_peak_fmt,
                            legacy.peakRoleTitle ?: "Veteran Professional",
                            legacy.peakRoleLevel
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.brand.accent
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            label = "Golden Handshake ${formatMoney(legacy.goldenHandshakeScaled, character.countryCode)}",
                            tone = Tone.POSITIVE
                        )
                        StatusPill(
                            label = "Annual Pension ${formatMoney(character.career.pensionAmount, character.countryCode)}",
                            tone = Tone.BRAND
                        )
                    }

                    LedgeCard(
                        variant = LedgeCardVariant.TINTED,
                        tone = Tone.WARM,
                        hasLedge = false,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val mentoredText = if (legacy.farewellMentoredNames.isNotEmpty()) {
                                stringResource(
                                    R.string.retire_farewell_toasts_fmt,
                                    legacy.farewellMentoredNames.joinToString(", ")
                                )
                            } else {
                                stringResource(R.string.retire_farewell_toasts_default)
                            }
                            Text(
                                text = mentoredText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.inkPrimary
                            )
                            if (legacy.awardsWon.isNotEmpty()) {
                                Text(
                                    text = stringResource(
                                        R.string.retire_farewell_awards_fmt,
                                        legacy.awardsWon.joinToString(", ")
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.positive.accent
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    LedgeButton(
                        text = stringResource(R.string.retire_farewell_btn_begin),
                        onClick = onDismiss,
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

/**
 * Reusable Career Legacy & CV Timeline card embedded in both CareerScreen and LifeSummaryScreen (Prompt 58).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareerTimelineSection(
    character: Character,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val legacy = character.career.careerLegacy
    val timeline = character.career.cvTimeline

    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = LedgeCardVariant.FLAT,
        tone = Tone.NEUTRAL,
        hasLedge = false,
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
                    text = stringResource(R.string.career_timeline_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                StatusPill(
                    label = "Peak L${legacy.peakRoleLevel}",
                    tone = Tone.BRAND
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                legacy.peakRoleTitle?.let {
                    StatusPill(label = it, tone = Tone.POSITIVE)
                }
                if (legacy.publicationsOrPatents > 0) {
                    StatusPill(
                        label = "${legacy.publicationsOrPatents} Publications/Patents",
                        tone = Tone.NEUTRAL
                    )
                }
                if (character.career.managementState.protegeGraduations > 0) {
                    StatusPill(
                        label = "${character.career.managementState.protegeGraduations} Proteges",
                        tone = Tone.WARM
                    )
                }
                legacy.awardsWon.forEach { award ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Canvas(modifier = Modifier.size(16.dp)) {
                            drawCircle(color = tokens.warm.accent, radius = 6.dp.toPx(), center = Offset(size.width / 2f, size.height * 0.42f))
                            drawLine(
                                color = tokens.brand.accent,
                                start = Offset(size.width * 0.35f, size.height * 0.72f),
                                end = Offset(size.width * 0.65f, size.height * 0.95f),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                        StatusPill(label = award, tone = Tone.POSITIVE)
                    }
                }
            }

            if (timeline.isEmpty()) {
                val fallbackHistory = character.career.jobHistory
                Text(
                    text = if (fallbackHistory.isEmpty()) {
                        stringResource(R.string.career_timeline_empty)
                    } else {
                        fallbackHistory.joinToString(" -> ")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary
                )
            } else {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(timeline.size) { idx ->
                        val entry = timeline[idx]
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LedgeCard(
                                modifier = Modifier.width(196.dp),
                                variant = LedgeCardVariant.TINTED,
                                tone = if (entry.endYear == null) Tone.POSITIVE else Tone.BRAND,
                                hasLedge = false,
                                cornerRadius = 12.dp,
                                contentPadding = PaddingValues(10.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    EmployerMonogramEmblem(
                                        employerName = entry.employerName,
                                        industryId = entry.industryId,
                                        size = 34.dp
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "${entry.jobTitle} (L${entry.roleLevel})",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = entry.employerName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.inkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${entry.startYear}–${entry.endYear ?: "Now"} · ${entry.separationReason}",
                                            style = TabularFigures,
                                            color = tokens.brand.accent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            if (idx < timeline.lastIndex) {
                                val nextEntry = timeline[idx + 1]
                                val gapYears = (nextEntry.startYear - (entry.endYear ?: nextEntry.startYear)).coerceAtLeast(0)
                                val levelStep = nextEntry.roleLevel - entry.roleLevel
                                Column(
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (gapYears > 0) {
                                        Canvas(modifier = Modifier.width(38.dp).height(10.dp)) {
                                            drawLine(
                                                color = tokens.warning.accent,
                                                start = Offset(0f, size.height / 2f),
                                                end = Offset(size.width, size.height / 2f),
                                                strokeWidth = 2.dp.toPx(),
                                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                                            )
                                        }
                                        Text(
                                            text = stringResource(R.string.cv_gap_segment_fmt, gapYears),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.warning.accent
                                        )
                                    } else if (levelStep > 0) {
                                        Canvas(modifier = Modifier.width(36.dp).height(14.dp)) {
                                            val midX = size.width / 2f
                                            drawLine(
                                                color = tokens.positive.accent,
                                                start = Offset(0f, size.height - 2.dp.toPx()),
                                                end = Offset(midX, size.height - 2.dp.toPx()),
                                                strokeWidth = 2.dp.toPx(),
                                                cap = StrokeCap.Round
                                            )
                                            drawLine(
                                                color = tokens.positive.accent,
                                                start = Offset(midX, size.height - 2.dp.toPx()),
                                                end = Offset(midX, 2.dp.toPx()),
                                                strokeWidth = 2.dp.toPx(),
                                                cap = StrokeCap.Round
                                            )
                                            drawLine(
                                                color = tokens.positive.accent,
                                                start = Offset(midX, 2.dp.toPx()),
                                                end = Offset(size.width, 2.dp.toPx()),
                                                strokeWidth = 2.dp.toPx(),
                                                cap = StrokeCap.Round
                                            )
                                        }
                                        Text(
                                            text = stringResource(R.string.cv_step_promotion_fmt, levelStep),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.positive.accent
                                        )
                                    } else {
                                        Canvas(modifier = Modifier.width(24.dp).height(10.dp)) {
                                            drawLine(
                                                color = tokens.hairline,
                                                start = Offset(0f, size.height / 2f),
                                                end = Offset(size.width, size.height / 2f),
                                                strokeWidth = 2.dp.toPx()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CareerTimelineSheet(
    character: Character,
    onDismiss: () -> Unit
) {
    SheetScaffold(
        title = stringResource(R.string.career_timeline_title),
        subtitle = stringResource(R.string.career_timeline_subtitle_fmt, character.career.cvTimeline.size.coerceAtLeast(character.career.jobHistory.size)),
        leadingIcon = AppIcons.Career,
        tone = Tone.BRAND,
        context = MaishaContext.CAREER,
        onDismiss = onDismiss
    ) {
        CareerTimelineSection(character = character)
    }
}
