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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import com.maisha.game.ui.theme.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.Job
import com.maisha.game.data.model.JobLadder
import com.maisha.game.data.model.PerformanceRating
import com.maisha.game.data.model.ProjectStatus
import com.maisha.game.data.model.WorkEffort
import com.maisha.game.domain.CareerEngine
import com.maisha.game.domain.HealthEngine
import com.maisha.game.domain.PromotionOddsProjection
import com.maisha.game.domain.RelocationEngine
import com.maisha.game.domain.career.CareerGraphService
import com.maisha.game.domain.career.CompetencyEngine
import com.maisha.game.domain.career.EmployerEngine
import com.maisha.game.ui.illustrations.SceneMood
import com.maisha.game.ui.illustrations.SceneProp
import com.maisha.game.ui.illustrations.SceneSpec
import com.maisha.game.ui.illustrations.SceneTimeOfDay
import com.maisha.game.ui.illustrations.StorySceneComposedCanvas
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.MoneyText
import com.maisha.game.ui.kit.StatBar
import com.maisha.game.ui.kit.StatOrbData
import com.maisha.game.ui.kit.StatOrbRow
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import kotlinx.collections.immutable.persistentListOf
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.HeroScenePalettes
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney

/**
 * Corporate / Active Career Hero Card displaying:
 * - Role medallion, job title, company name & tenure badge
 * - Current salary in tabular Fredoka numerals + effort trajectory chip
 * - [CareerSixRankRoad] across Entry -> Mid -> Senior -> Lead -> Director -> Executive
 * - [SalarySparkline] trajectory across progression rungs
 * - Next-rank requirements checklist chips & live Promotion Odds meter
 * - Performance & Workplace Stress linear [StatBar]s with semantic thresholds
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareerHeroCard(
    character: Character,
    job: Job,
    promoReady: Boolean,
    modifier: Modifier = Modifier,
    projection: PromotionOddsProjection? = null,
    onSelectBranch: ((String) -> Unit)? = null
) {
    val tokens = MaishaKitTheme.tokens
    val context = LocalContext.current
    val resolvedProjection = projection ?: remember(
        character.career,
        character.education.stage,
        character.stats.smarts
    ) {
        CareerEngine(HealthEngine(), RelocationEngine()).projectPromotionOdds(character)
    }
    val graphSnapshot = remember(
        character.career.roleId,
        character.career.pathId,
        character.career.branchId,
        character.career.preferredBranchId,
        job
    ) {
        CareerGraphService.snapshot(character.career, job)
    }

    val companyName = character.career.companyName ?: stringResource(R.string.career_company_unknown)
    val performance = character.career.performance.toInt().coerceIn(0, 100)
    val stress = character.career.stress.toInt().coerceIn(0, 100)
    val maxLevel = graphSnapshot.maxLevel.coerceAtLeast(1)

    val (roleIcon, roleTone) = resolveRoleBadge(job)
    val heroTone = if (promoReady) Tone.WARM else roleTone
    val heroColors = tokens.resolve(heroTone)

    val effortPill = when {
        promoReady -> stringResource(R.string.career_projected_raise_promo) to Tone.WARM
        character.career.plannedWorkEffort == WorkEffort.GRIND ->
            stringResource(R.string.career_projected_raise_grind) to Tone.WARNING
        character.career.plannedWorkEffort == WorkEffort.COAST ->
            stringResource(R.string.career_projected_raise_coast) to Tone.MUTED
        else -> stringResource(R.string.career_projected_raise_normal) to Tone.BRAND
    }

    val perfLabel = when {
        performance >= 85 -> stringResource(R.string.performance_state_stellar)
        performance >= 65 -> stringResource(R.string.performance_state_strong)
        performance >= 40 -> stringResource(R.string.performance_state_satisfactory)
        else -> stringResource(R.string.performance_state_at_risk)
    }
    val stressLabel = when {
        stress >= 80 -> stringResource(R.string.burnout_warning_critical)
        stress >= 55 -> stringResource(R.string.burnout_warning_elevated)
        else -> stringResource(R.string.burnout_warning_calm)
    }

    val activeTierIndex = if (maxLevel <= 1) {
        0
    } else if (job.level >= maxLevel && maxLevel >= 5) {
        5
    } else {
        (((job.level - 1) * 5) / (maxLevel - 1)).coerceIn(0, 5)
    }

    val activeEmployer = remember(character.career.currentEmployerId, character.career.employersById, job.id) {
        character.career.currentEmployerId?.let { character.career.employersById[it] }
            ?: EmployerEngine.ensureEmployerInitialized(character).let { ensured ->
                ensured.career.currentEmployerId?.let { ensured.career.employersById[it] }
            }
    }
    val bannerSceneSpec = remember(character.career.industryId, character.countryCode, companyName, promoReady) {
        val season = HeroScenePalettes.seasonFor(character.countryCode, character.age)
        SceneSpec(
            setting = resolveIndustryStorySetting(character.career.industryId),
            timeOfDay = SceneTimeOfDay.MORNING,
            season = season,
            weather = HeroScenePalettes.weatherFor(character.countryCode, season, character.age, isHospitalOrInterior = true),
            props = listOf(SceneProp.LAPTOP, SceneProp.COFFEE_MUG),
            npcSlots = emptyList(),
            mood = if (promoReady) SceneMood.WARM_JOY else SceneMood.CRISP_FOCUS,
            countryCode = character.countryCode,
            category = StoryEventCategory.CAREER,
            moneyAppLabel = CountryCatalog.flavorFor(character.countryCode).popularMoneyAppOrBank ?: "Bank",
            countryMotif = resolveCountryMotif(character.countryCode),
            variantSeed = companyName.hashCode()
        )
    }

    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = LedgeCardVariant.RAISED,
        tone = heroTone,
        hasLedge = true,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Illustrated Employer Industry StoryScene Banner + Latest Review Pill (Prompt 60)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                StorySceneComposedCanvas(
                    spec = bannerSceneSpec,
                    modifier = Modifier.fillMaxSize(),
                    resultZoom = false
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, tokens.surface.copy(alpha = 0.78f))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = stringResource(R.string.career_hero_level_badge_fmt, job.level, maxLevel),
                        tone = heroTone
                    )
                    character.career.lastPerformanceReview?.let { rev ->
                        val revTone = when (rev.rating) {
                            PerformanceRating.EXCEEDS -> Tone.POSITIVE
                            PerformanceRating.MEETS -> Tone.INFO
                            PerformanceRating.NEEDS_IMPROVEMENT -> Tone.WARNING
                            PerformanceRating.UNACCEPTABLE -> Tone.DANGER
                        }
                        StatusPill(
                            label = "Review: ${ratingString(rev.rating)} (${rev.score})",
                            tone = revTone
                        )
                    }
                }
            }

            // Header row: procedural vector monogram + job title/company + tenure
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EmployerMonogramEmblem(
                        employerName = companyName,
                        industryId = character.career.industryId,
                        size = 46.dp
                    )

                    Column {
                        Text(
                            text = job.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = companyName,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = tokens.inkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                StatusPill(
                    label = stringResource(
                        R.string.format_tenure_years,
                        character.career.yearsAtCurrentJob.coerceAtLeast(1)
                    ),
                    tone = Tone.NEUTRAL
                )
            }

            // Annual Salary + Effort Trajectory + Compact 6-Axis Culture Radar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MoneyText(
                            amount = job.baseSalary,
                            countryCode = character.countryCode,
                            style = TabularFigures.copy(fontSize = 21.sp),
                            fontWeight = FontWeight.Black,
                            usePositiveColor = true,
                            enableSparkle = false
                        )
                        Text(
                            text = stringResource(R.string.career_salary_per_year_suffix),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkSecondary
                        )
                    }
                    StatusPill(
                        label = effortPill.first,
                        tone = effortPill.second
                    )
                }
                if (activeEmployer != null) {
                    CultureRadarChart(
                        culture = activeEmployer.culture,
                        size = 82.dp
                    )
                }
            }

            // Career 2.0 Path, Level, Branch & Next Roles Chips
            if (graphSnapshot.path != null) {
                val pathLabel = resolveCareerKeyText(context, graphSnapshot.path.titleKey, graphSnapshot.path.defaultTitle)
                val branchLabel = graphSnapshot.currentBranch?.let { b ->
                    resolveCareerKeyText(context, b.titleKey, b.defaultTitle)
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            label = stringResource(
                                R.string.career_hero_path_level_fmt,
                                pathLabel,
                                graphSnapshot.currentLevel,
                                maxLevel
                            ),
                            tone = Tone.BRAND,
                            leadingIcon = AppIcons.Career
                        )
                        if (!branchLabel.isNullOrBlank()) {
                            StatusPill(
                                label = stringResource(R.string.career_hero_branch_fmt, branchLabel),
                                tone = Tone.INFO
                            )
                        }
                        if (graphSnapshot.currentRole != null) {
                            val roleFit = CompetencyEngine.computeRoleFit(character, graphSnapshot.currentRole)
                            StatusPill(
                                label = stringResource(R.string.career_role_fit_fmt, roleFit.fitScore),
                                tone = when {
                                    roleFit.fitScore >= 78 -> Tone.POSITIVE
                                    roleFit.fitScore >= 55 -> Tone.WARM
                                    else -> Tone.DANGER
                                }
                            )
                        }
                    }

                    if (graphSnapshot.nextRoles.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.career_hero_next_roles_header),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkSecondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            graphSnapshot.nextRoles.forEach { nextRole ->
                                val roleTitle = resolveCareerKeyText(context, nextRole.titleKey, nextRole.defaultTitle)
                                val nextBranch = graphSnapshot.path.branchById(nextRole.branchId)
                                val nextBranchName = nextBranch?.let {
                                    resolveCareerKeyText(context, it.titleKey, it.defaultTitle)
                                }
                                val isFork = graphSnapshot.nextRoles.size > 1
                                val chipLabel = if (isFork && !nextBranchName.isNullOrBlank()) {
                                    stringResource(
                                        R.string.career_hero_next_branch_fmt,
                                        nextBranchName,
                                        roleTitle,
                                        nextRole.level
                                    )
                                } else {
                                    stringResource(
                                        R.string.career_hero_next_role_fmt,
                                        roleTitle,
                                        nextRole.level
                                    )
                                }
                                val isPreferred = graphSnapshot.preferredBranchId == nextRole.branchId
                                TagChip(
                                    label = chipLabel,
                                    selected = isPreferred || graphSnapshot.nextRoles.size == 1,
                                    tone = if (isPreferred) Tone.WARM else Tone.NEUTRAL,
                                    onClick = if (isFork && onSelectBranch != null) {
                                        { onSelectBranch(nextRole.branchId) }
                                    } else {
                                        null
                                    }
                                )
                            }
                        }
                    } else {
                        StatusPill(
                            label = stringResource(R.string.career_hero_peak_role),
                            tone = Tone.WARM,
                            leadingIcon = AppIcons.HeirCrown
                        )
                    }
                }
            }

            // 6-Rank Corporate Road
            CareerSixRankRoad(
                activeTierIndex = activeTierIndex,
                currentLevel = job.level,
                maxLevel = maxLevel,
                currentSalary = job.baseSalary,
                countryCode = character.countryCode
            )

            // Salary Sparkline across career levels / years
            SalarySparkline(
                job = job,
                career = character.career,
                countryCode = character.countryCode
            )

            // Prompt 48: Annual Role Goal meters & active Stretch Projects inside Career Hero
            if (character.career.annualGoals.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = stringResource(R.string.career_goals_hero_header),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkSecondary
                    )
                    character.career.annualGoals.forEach { goal ->
                        val goalTone = when {
                            goal.progressPct >= 80 -> Tone.POSITIVE
                            goal.progressPct >= 50 -> Tone.INFO
                            else -> Tone.WARNING
                        }
                        val goalColors = tokens.resolve(goalTone)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${goal.title} · ${goal.targetLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = stringResource(R.string.career_goals_hero_pct_fmt, goal.progressPct),
                                    style = TabularFigures.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = goalColors.accent
                                    )
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(tokens.surfaceSunken)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((goal.progressPct / 100f).coerceIn(0.04f, 1f))
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(goalColors.accent)
                                )
                            }
                        }
                    }
                    val activeStretch = character.career.activeStretchProjects.filter { it.status == ProjectStatus.ACTIVE }
                    if (activeStretch.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            activeStretch.forEach { proj ->
                                StatusPill(
                                    label = stringResource(
                                        R.string.career_stretch_hero_fmt,
                                        proj.title,
                                        proj.yearsCompleted,
                                        proj.durationYears
                                    ),
                                    tone = Tone.WARM
                                )
                            }
                        }
                    }
                }
            }

            // Next-Rank Requirements Checklist Chips + Promotion Odds Meter
            if (!resolvedProjection.isAtTopRank) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.surfaceSunken.copy(alpha = 0.65f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.career_next_rank_header),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.inkSecondary
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val perfReqTone = if (resolvedProjection.performanceMet) Tone.POSITIVE else Tone.NEUTRAL
                        StatusPill(
                            label = stringResource(
                                R.string.career_req_perf_fmt,
                                resolvedProjection.currentPerformance,
                                resolvedProjection.effectivePerformanceThreshold
                            ),
                            tone = perfReqTone,
                            leadingIcon = if (resolvedProjection.performanceMet) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.RadioButtonUnchecked
                            }
                        )
                        StatusPill(
                            label = stringResource(R.string.career_req_boss),
                            tone = if (resolvedProjection.bossStandingMet) Tone.POSITIVE else Tone.DANGER,
                            leadingIcon = if (resolvedProjection.bossStandingMet) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.RadioButtonUnchecked
                            }
                        )
                        StatusPill(
                            label = stringResource(R.string.career_req_tenure),
                            tone = if (resolvedProjection.tenureMet) Tone.POSITIVE else Tone.MUTED,
                            leadingIcon = if (resolvedProjection.tenureMet) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.RadioButtonUnchecked
                            }
                        )
                        if (resolvedProjection.hasMentorAdvocate) {
                            StatusPill(
                                label = stringResource(R.string.career_req_mentor_boost),
                                tone = Tone.INFO,
                                leadingIcon = AppIcons.Advice
                            )
                        }
                    }

                    val promoOddsTone = when {
                        resolvedProjection.oddsPercent >= 75 -> Tone.POSITIVE
                        resolvedProjection.oddsPercent >= 40 -> Tone.WARM
                        else -> Tone.BRAND
                    }
                    StatBar(
                        label = stringResource(R.string.career_promo_odds_label),
                        value = resolvedProjection.oddsPercent,
                        icon = AppIcons.Career,
                        tone = promoOddsTone
                    )
                }
            } else {
                StatusPill(
                    label = stringResource(R.string.career_req_top_rank),
                    tone = Tone.WARM,
                    leadingIcon = AppIcons.HeirCrown
                )
            }

            // Performance, Workplace Stress & Promotion Orbs
            StatOrbRow(
                items = persistentListOf(
                    StatOrbData(
                        id = "career_perf",
                        label = stringResource(R.string.stat_performance),
                        value = performance,
                        icon = AppIcons.Performance
                    ),
                    StatOrbData(
                        id = "career_stress",
                        label = stringResource(R.string.stat_workplace_stress),
                        value = stress,
                        icon = AppIcons.Condition,
                        invertPolarity = true
                    ),
                    StatOrbData(
                        id = "career_promo",
                        label = stringResource(R.string.career_promo_odds_label),
                        value = resolvedProjection.oddsPercent,
                        icon = AppIcons.Career
                    )
                ),
                orbSize = 48.dp
            )

            // Performance & Workplace Stress Detail Strips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBar(
                    label = "${stringResource(R.string.stat_performance)} · $perfLabel",
                    value = performance,
                    icon = AppIcons.Performance,
                    tone = when {
                        performance >= 75 -> Tone.POSITIVE
                        performance >= 45 -> Tone.BRAND
                        else -> Tone.DANGER
                    }
                )
                StatBar(
                    label = "${stringResource(R.string.stat_workplace_stress)} · $stressLabel",
                    value = stress,
                    icon = AppIcons.Condition,
                    invertPolarity = true
                )
            }
        }
    }
}

private fun resolveRoleBadge(job: Job): Pair<ImageVector, Tone> = when {
    job.isMilitary -> AppIcons.MilitaryShield to Tone.POSITIVE
    job.id.contains("doctor", ignoreCase = true) ||
        job.id.contains("nurse", ignoreCase = true) ||
        job.id.contains("surgeon", ignoreCase = true) -> AppIcons.HealthHospital to Tone.INFO
    job.id.contains("dev", ignoreCase = true) ||
        job.id.contains("engineer", ignoreCase = true) ||
        job.id.contains("tech", ignoreCase = true) -> AppIcons.Performance to Tone.BRAND
    job.id.contains("law", ignoreCase = true) ||
        job.id.contains("judge", ignoreCase = true) -> AppIcons.CourtGavel to Tone.WARM
    else -> AppIcons.Career to Tone.BRAND
}

private fun resolveCareerKeyText(
    context: android.content.Context,
    key: String,
    fallback: String
): String {
    if (key.isBlank()) return fallback
    val resId = context.resources.getIdentifier(key, "string", context.packageName)
    return if (resId != 0) context.getString(resId) else fallback
}
