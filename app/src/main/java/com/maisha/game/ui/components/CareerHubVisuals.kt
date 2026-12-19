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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.EconomyScaler
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.JobOffer
import com.maisha.game.data.model.ResignationMode
import com.maisha.game.domain.NegotiationTactics
import com.maisha.game.domain.career.EmployerEngine
import com.maisha.game.ui.illustrations.NpcSlotPlacement
import com.maisha.game.ui.illustrations.SceneMood
import com.maisha.game.ui.illustrations.SceneProp
import com.maisha.game.ui.illustrations.SceneSpec
import com.maisha.game.ui.illustrations.SceneTimeOfDay
import com.maisha.game.ui.illustrations.StorySceneComposedCanvas
import com.maisha.game.ui.illustrations.StorySceneSetting
import com.maisha.game.ui.kit.BannerSeverity
import com.maisha.game.ui.kit.InlineBanner
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.StatBar
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.HeroScenePalettes
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

fun resolveIndustryStorySetting(industryId: String?): StorySceneSetting = when (industryId) {
    "healthcare" -> StorySceneSetting.CLINIC
    "law_justice" -> StorySceneSetting.COURTROOM
    "finance" -> StorySceneSetting.BANK
    "education", "science_research" -> StorySceneSetting.LECTURE_HALL
    "construction_trades", "manufacturing", "energy_mining" -> StorySceneSetting.WORKSHOP
    "agriculture_food" -> StorySceneSetting.FARM
    "hospitality_tourism" -> StorySceneSetting.RESTAURANT
    "retail_sales" -> StorySceneSetting.SHOP
    "media_creative" -> StorySceneSetting.STAGE
    "public_service", "security_military" -> StorySceneSetting.COMMUNITY_HALL
    "transport_logistics" -> StorySceneSetting.AIRPORT
    else -> StorySceneSetting.OPEN_PLAN_OFFICE
}

fun resolveIndustryTone(industryId: String?): Tone = when (industryId) {
    "healthcare", "education", "public_service" -> Tone.INFO
    "finance", "energy_mining" -> Tone.POSITIVE
    "law_justice", "hospitality_tourism", "security_military" -> Tone.WARM
    else -> Tone.BRAND
}

/**
 * Deterministic procedural geometric monogram emblem for employers across Hero Cards,
 * CV Timelines, and Offer Comparison Scenes.
 */
@Composable
fun EmployerMonogramEmblem(
    employerName: String,
    industryId: String?,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp
) {
    val tokens = MaishaKitTheme.tokens
    val tone = resolveIndustryTone(industryId)
    val toneColors = tokens.resolve(tone)
    val initials = remember(employerName) {
        val parts = employerName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.size == 1 && parts[0].length >= 2 -> parts[0].take(2).uppercase()
            parts.size == 1 -> parts[0].first().uppercaseChar().toString()
            else -> "CO"
        }
    }
    val shapeMode = remember(employerName) { abs(employerName.hashCode()) % 3 }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val r = minOf(w, h) * 0.45f
            val path = Path()
            when (shapeMode) {
                0 -> {
                    // Hexagonal crest
                    for (i in 0 until 6) {
                        val a = -PI / 2.0 + (2.0 * PI * i / 6.0)
                        val px = cx + (r * cos(a)).toFloat()
                        val py = cy + (r * sin(a)).toFloat()
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()
                }
                1 -> {
                    // Chamfered shield crest
                    path.moveTo(cx, cy - r)
                    path.lineTo(cx + r * 0.92f, cy - r * 0.55f)
                    path.lineTo(cx + r * 0.78f, cy + r * 0.45f)
                    path.lineTo(cx, cy + r)
                    path.lineTo(cx - r * 0.78f, cy + r * 0.45f)
                    path.lineTo(cx - r * 0.92f, cy - r * 0.55f)
                    path.close()
                }
                else -> {
                    // Rounded octagonal diamond emblem
                    for (i in 0 until 8) {
                        val a = -PI / 8.0 + (2.0 * PI * i / 8.0)
                        val px = cx + (r * cos(a)).toFloat()
                        val py = cy + (r * sin(a)).toFloat()
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()
                }
            }
            drawPath(path = path, color = toneColors.container)
            drawPath(
                path = path,
                color = toneColors.accent,
                style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round)
            )
        }
        Text(
            text = initials,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Black,
            color = toneColors.accent,
            fontSize = if (size >= 44.dp) 13.sp else 11.sp
        )
    }
}

/**
 * Illustrated section medallion used as leading badge inside Career Hub DrillDown cards.
 */
@Composable
fun CareerSectionMedallion(
    icon: ImageVector,
    tone: Tone,
    isLocked: Boolean = false,
    size: Dp = 40.dp
) {
    val tokens = MaishaKitTheme.tokens
    val resolved = tokens.resolve(if (isLocked) Tone.MUTED else tone)
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        resolved.container,
                        resolved.accent.copy(alpha = 0.16f)
                    )
                )
            )
            .border(BorderStroke(1.dp, resolved.border), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isLocked) AppIcons.Lock else icon,
            contentDescription = null,
            tint = if (isLocked) tokens.inkTertiary else resolved.accent,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Dedicated Hero Card for active independent freelancers (Prompt 60).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FreelanceHubHeroCard(
    character: Character,
    onOpenFreelanceHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val f = character.career.freelanceState
    val toneColors = tokens.resolve(Tone.POSITIVE)

    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = LedgeCardVariant.RAISED,
        tone = Tone.POSITIVE,
        hasLedge = true,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EmployerMonogramEmblem(
                        employerName = f.fieldLabel,
                        industryId = character.career.industryId,
                        size = 44.dp
                    )
                    Column {
                        Text(
                            text = f.fieldLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.career_hub_freelance_dayrate_fmt,
                                formatMoney(f.dayRateScaled, character.countryCode)
                            ),
                            style = TabularFigures,
                            fontWeight = FontWeight.SemiBold,
                            color = toneColors.accent
                        )
                    }
                }
                StatusPill(
                    label = stringResource(R.string.career_hub_freelance_pill, f.clients.size),
                    tone = Tone.POSITIVE
                )
            }

            StatBar(
                label = stringResource(R.string.career_hub_freelance_util_fmt, f.utilisationPct),
                value = f.utilisationPct.coerceIn(0, 100),
                icon = AppIcons.Wealth,
                tone = Tone.POSITIVE
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    label = stringResource(R.string.career_hub_gig_rating_fmt, f.gigRatingPct),
                    tone = Tone.INFO
                )
                StatusPill(
                    label = stringResource(
                        R.string.career_hub_receivables_fmt,
                        formatMoney(f.pendingReceivablesScaled, character.countryCode)
                    ),
                    tone = if (f.pendingReceivablesScaled > 0) Tone.WARM else Tone.NEUTRAL
                )
            }

            LedgeButton(
                text = stringResource(R.string.career_hub_open_freelance_btn),
                onClick = onOpenFreelanceHub,
                variant = LedgeButtonVariant.PRIMARY,
                tone = Tone.POSITIVE,
                size = LedgeButtonSize.MEDIUM,
                fillMaxWidth = true
            )
        }
    }
}

/**
 * Designed Hero Card for Unemployed / Job-Seeking / Apprentice adults so the Career Hub
 * always provides a rich focal summary card (Prompt 60).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JobSeekerOrApprenticeHeroCard(
    character: Character,
    hireChancePct: Int?,
    onOpenJobMarket: () -> Unit,
    onOpenRecovery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaishaKitTheme.tokens
    val unemp = character.career.unemploymentState
    val inApprenticeship = character.career.activeApprenticeshipYearsRemaining > 0
    val heroTone = when {
        unemp.isActive && unemp.savingsRunwayMonths < 5 -> Tone.DANGER
        unemp.isActive -> Tone.WARNING
        inApprenticeship -> Tone.INFO
        else -> Tone.BRAND
    }
    val profile = remember(character.countryCode) { CountryCatalog.workProfileFor(character.countryCode) }
    val sceneSpec = remember(character.countryCode, character.age, heroTone) {
        val season = HeroScenePalettes.seasonFor(character.countryCode, character.age)
        SceneSpec(
            setting = if (inApprenticeship) StorySceneSetting.WORKSHOP else StorySceneSetting.COMMUNITY_HALL,
            timeOfDay = SceneTimeOfDay.MORNING,
            season = season,
            weather = HeroScenePalettes.weatherFor(character.countryCode, season, character.age, isHospitalOrInterior = true),
            props = listOf(SceneProp.LAPTOP, SceneProp.LOCAL_TRANSPORT),
            npcSlots = emptyList(),
            mood = if (unemp.isActive) SceneMood.SEPIA_MEMORY else SceneMood.CRISP_FOCUS,
            countryCode = character.countryCode,
            category = StoryEventCategory.CAREER,
            moneyAppLabel = CountryCatalog.flavorFor(character.countryCode).popularMoneyAppOrBank ?: "Bank",
            countryMotif = resolveCountryMotif(character.countryCode),
            variantSeed = character.age + 19
        )
    }

    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = LedgeCardVariant.RAISED,
        tone = heroTone,
        hasLedge = true,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                StorySceneComposedCanvas(
                    spec = sceneSpec,
                    modifier = Modifier.fillMaxSize(),
                    resultZoom = false
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, tokens.surface.copy(alpha = 0.72f))
                            )
                        )
                )
                StatusPill(
                    label = when {
                        inApprenticeship -> profile.apprenticeshipName ?: stringResource(R.string.career_hub_apprentice_pill)
                        unemp.isActive -> stringResource(R.string.career_hub_unemployed_pill)
                        else -> stringResource(R.string.career_hub_seeker_pill)
                    },
                    tone = heroTone,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                )
            }

            if (unemp.isActive) {
                Text(
                    text = unemp.lastRoleTitle?.let {
                        stringResource(R.string.jobloss_subtitle_fmt, it, character.career.unemploymentGapYears)
                    } ?: stringResource(R.string.jobloss_subtitle_default),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                StatBar(
                    label = "${stringResource(R.string.jobloss_runway_title)} · ${unemp.savingsRunwayMonths} mo",
                    value = ((unemp.savingsRunwayMonths * 100) / 18).coerceIn(0, 100),
                    icon = AppIcons.Wealth,
                    tone = heroTone
                )
                LedgeButton(
                    text = stringResource(R.string.section_jobloss_recovery),
                    onClick = onOpenRecovery,
                    variant = LedgeButtonVariant.PRIMARY,
                    tone = heroTone,
                    size = LedgeButtonSize.MEDIUM,
                    fillMaxWidth = true
                )
            } else {
                Text(
                    text = if (inApprenticeship) {
                        stringResource(
                            R.string.career_hub_apprentice_desc_fmt,
                            character.career.activeApprenticeshipYearsRemaining
                        )
                    } else {
                        stringResource(R.string.career_hub_seeker_title)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary
                )
                if (hireChancePct != null) {
                    StatBar(
                        label = stringResource(R.string.career_hub_hire_readiness),
                        value = hireChancePct.coerceIn(0, 100),
                        icon = AppIcons.Career,
                        tone = Tone.POSITIVE
                    )
                }
                LedgeButton(
                    text = stringResource(R.string.section_job_market),
                    onClick = onOpenJobMarket,
                    variant = LedgeButtonVariant.PRIMARY,
                    tone = Tone.BRAND,
                    size = LedgeButtonSize.MEDIUM,
                    fillMaxWidth = true
                )
            }
        }
    }
}

/**
 * Full-screen Story Scene Modal for comparing current job/employer vs pending offer (including
 * dual 6-axis Culture Radar comparison, Total Comp breakdown, Notice & Negotiation) (Prompt 60).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OfferComparisonSceneModal(
    character: Character,
    offer: JobOffer,
    onNegotiateOffer: (String, NegotiationTactics, Int) -> Unit,
    onAcceptOffer: (String, ResignationMode) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    var selectedAskPct by remember { mutableIntStateOf(10) }
    var resignationMode by remember { mutableStateOf(ResignationMode.AMICABLE_NOTICE) }

    val currentEmployer = remember(character.career.currentEmployerId, character.career.employersById) {
        character.career.currentEmployerId?.let { character.career.employersById[it] }
            ?: if (character.career.currentJob != null) {
                EmployerEngine.ensureEmployerInitialized(character).let { ensured ->
                    ensured.career.currentEmployerId?.let { ensured.career.employersById[it] }
                }
            } else null
    }

    val sceneSpec = remember(character.countryCode, offer.id, offer.industryId) {
        val season = HeroScenePalettes.seasonFor(character.countryCode, character.age)
        SceneSpec(
            setting = resolveIndustryStorySetting(offer.industryId),
            timeOfDay = SceneTimeOfDay.AFTERNOON,
            season = season,
            weather = HeroScenePalettes.weatherFor(character.countryCode, season, character.age, isHospitalOrInterior = true),
            props = listOf(SceneProp.LAPTOP, SceneProp.COFFEE_MUG),
            npcSlots = listOf(NpcSlotPlacement(side = 1, scale = 1.0f, variant = 1)),
            mood = SceneMood.CRISP_FOCUS,
            countryCode = character.countryCode,
            category = StoryEventCategory.CAREER,
            moneyAppLabel = CountryCatalog.flavorFor(character.countryCode).popularMoneyAppOrBank ?: "Bank",
            countryMotif = resolveCountryMotif(character.countryCode),
            variantSeed = offer.id.hashCode()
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
                        .height(185.dp)
                ) {
                    StorySceneComposedCanvas(
                        spec = sceneSpec,
                        modifier = Modifier.fillMaxSize(),
                        resultZoom = true
                    )
                    StatusPill(
                        label = stringResource(R.string.offer_scene_badge),
                        tone = Tone.POSITIVE,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EmployerMonogramEmblem(
                            employerName = offer.employer.name,
                            industryId = offer.industryId,
                            size = 48.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = offer.jobTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = tokens.inkPrimary
                            )
                            Text(
                                text = "${offer.employer.name} · ${offer.employer.city}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.inkSecondary
                            )
                        }
                    }

                    // Side-by-side Current vs New Offer comparison at 360dp
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LedgeCard(
                            modifier = Modifier.weight(1f),
                            variant = LedgeCardVariant.FLAT,
                            tone = Tone.NEUTRAL,
                            hasLedge = false,
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.offer_compare_current),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.inkSecondary
                                )
                                val currentPay = character.career.currentJob?.baseSalary ?: 0
                                Text(
                                    text = if (currentPay > 0) "${formatMoney(currentPay, character.countryCode)}/yr" else "Open",
                                    style = TabularFigures,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.inkPrimary
                                )
                                if (currentEmployer != null) {
                                    CultureRadarChart(culture = currentEmployer.culture, size = 88.dp)
                                    Text(
                                        text = currentEmployer.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Text(
                                        text = stringResource(R.string.offer_compare_no_role),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.inkTertiary
                                    )
                                }
                            }
                        }

                        LedgeCard(
                            modifier = Modifier.weight(1f),
                            variant = LedgeCardVariant.TINTED,
                            tone = Tone.POSITIVE,
                            hasLedge = false,
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.offer_compare_new),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.positive.accent
                                )
                                Text(
                                    text = "${formatMoney(offer.baseSalary, character.countryCode)}/yr",
                                    style = TabularFigures,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = tokens.positive.accent
                                )
                                CultureRadarChart(culture = offer.employer.culture, size = 88.dp)
                                Text(
                                    text = "+${offer.bonusPct}% · ${offer.commuteSummary}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            label = "Benefits +${formatMoney(offer.estimatedBenefitsCash, character.countryCode)}",
                            tone = Tone.BRAND
                        )
                        StatusPill(
                            label = "${offer.noticeWeeksRequired}w Notice",
                            tone = Tone.INFO
                        )
                        StatusPill(
                            label = "Flex ${offer.employerFlexibility}/22",
                            tone = Tone.NEUTRAL
                        )
                    }

                    if (!offer.negotiated) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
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

                    if (character.career.currentJob != null) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = resignationMode == ResignationMode.AMICABLE_NOTICE,
                                onClick = { resignationMode = ResignationMode.AMICABLE_NOTICE },
                                label = { Text(stringResource(R.string.offer_resign_amicable)) }
                            )
                            FilterChip(
                                selected = resignationMode == ResignationMode.IMMEDIATE_WALKOUT,
                                onClick = { resignationMode = ResignationMode.IMMEDIATE_WALKOUT },
                                label = { Text(stringResource(R.string.offer_resign_immediate)) }
                            )
                        }
                    }

                    LedgeButton(
                        text = stringResource(R.string.market_accept_offer_btn),
                        onClick = {
                            onAcceptOffer(offer.id, resignationMode)
                            onDismiss()
                        },
                        variant = LedgeButtonVariant.PRIMARY,
                        tone = Tone.POSITIVE,
                        size = LedgeButtonSize.MEDIUM,
                        fillMaxWidth = true
                    )

                    LedgeButton(
                        text = stringResource(R.string.btn_close),
                        onClick = onDismiss,
                        variant = LedgeButtonVariant.SECONDARY,
                        tone = Tone.NEUTRAL,
                        size = LedgeButtonSize.SMALL,
                        fillMaxWidth = true
                    )
                }
            }
        }
    }
}
