package com.maisha.game.ui.components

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
import androidx.compose.material.icons.Icons
import com.maisha.game.ui.theme.icons.rounded.AccountBalance
import com.maisha.game.ui.theme.icons.rounded.EmojiEvents
import com.maisha.game.ui.theme.icons.rounded.Gavel
import com.maisha.game.ui.theme.icons.rounded.School
import com.maisha.game.ui.theme.icons.rounded.Security
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.FlavorInterpolator
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.CreditRatingTier
import com.maisha.game.data.model.PassionTier
import com.maisha.game.domain.CollectionsCatalog
import com.maisha.game.domain.DailyStreakState
import com.maisha.game.domain.LifeArchetypeEngine
import com.maisha.game.ui.avatar.WardrobeOutfitOption
import com.maisha.game.ui.avatar.isOutfitAllowedForAge
import com.maisha.game.ui.avatar.resolveCharacterOutfitStyle
import com.maisha.game.ui.kit.LedgeButton
import com.maisha.game.ui.kit.LedgeButtonSize
import com.maisha.game.ui.kit.LedgeButtonVariant
import com.maisha.game.ui.kit.MoneyText
import com.maisha.game.ui.kit.SheetScaffold
import com.maisha.game.ui.kit.StatBar
import com.maisha.game.ui.kit.StatOrbData
import com.maisha.game.ui.kit.StatOrbRow
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.TagChip
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LightMaishaKitTokens
import com.maisha.game.ui.theme.LocalKitTokens
import com.maisha.game.ui.theme.MaishaContext
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.avatar.ExpressionResolver
import com.maisha.game.ui.theme.StatMoney
import com.maisha.game.ui.theme.TealPrimary
import kotlinx.collections.immutable.persistentListOf
import com.maisha.game.util.formatMoney
import com.maisha.game.ui.theme.MaishaKitTheme

/**
 * Character Dossier Sheet: Tucks secondary stats (Credit Score, Karma, Fame, Aptitudes,
 * Community Standing, Consequence Flags) into a clean, arcade-styled dossier sheet
 * so the main screen remains focused on life events and primary progression.
 */
/** CompositionLocal supplying wardrobe & portrait frame persistence without expanding LifeScreen JVM param count. */
@Immutable
data class LifeWardrobeActions(
    val onSelectOutfitPreset: (String?) -> Unit = {},
    val onSelectFrameAndPlate: (String, String?) -> Unit = { _, _ -> }
)

val LocalLifeWardrobeActions = staticCompositionLocalOf { LifeWardrobeActions() }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CharacterDossierSheet(
    character: Character,
    netWorth: Int,
    equippedFrameId: String = DailyStreakState.DEFAULT_FRAME_ID,
    unlockedFrameIds: Set<String> = setOf(DailyStreakState.DEFAULT_FRAME_ID, "frame_bronze"),
    onSelectOutfitPreset: (String?) -> Unit = {},
    onSelectFrameAndPlate: (String, String?) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val expression = remember(character.stats.happiness, character.stats.health) {
        ExpressionResolver.resolveExpression(character, null)
    }
    var showWardrobePanel by remember { mutableStateOf(false) }
    val resolvedOutfit = remember(character) { resolveCharacterOutfitStyle(character) }

    val creditScore = character.finance.creditScore
    val creditTier = remember(creditScore) {
        CreditRatingTier.forScore(creditScore)
    }
    val chapterKey = remember(character.age, netWorth) {
        LifeArchetypeEngine.resolveChapterKey(character, netWorth)
    }

    val ageText = stringResource(R.string.format_age, character.age)
    val chapterText = stringResource(LifeArchetypeStrings.chapterStringRes(chapterKey))
    SheetScaffold(
        title = character.name,
        subtitle = "$ageText · $chapterText",
        leadingIcon = AppIcons.Achievements,
        tone = Tone.WARM,
        context = MaishaContext.LEGACY,
        sheetState = sheetState,
        onDismiss = onDismiss
    ) {
            // Identity Strip: Avatar + Country Flag
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(MaishaKitTheme.tokens.surfaceSunken)
                        .border(1.5.dp, TealPrimary.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    PersonAvatar(
                        avatarConfig = character.avatarConfig,
                        size = 50,
                        age = character.age,
                        expression = expression,
                        forPlayerCharacter = true,
                        hideFromAccessibility = true,
                        seed = "${character.gender.name}-${character.name}",
                        frameId = equippedFrameId,
                        outfitStyle = resolvedOutfit,
                        countryCode = character.countryCode,
                        backgroundPlateId = character.avatarConfig.backgroundPlateId ?: equippedFrameId,
                        generationNumber = character.generationNumber
                    )
                }

                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CountryFlag(countryCode = character.countryCode, size = 18.dp)
                    StatusPill(label = ageText, tone = Tone.NEUTRAL)
                    StatusPill(label = chapterText, tone = Tone.WARM)
                    LedgeButton(
                        text = stringResource(R.string.dossier_wardrobe_action),
                        onClick = { showWardrobePanel = !showWardrobePanel },
                        variant = if (showWardrobePanel) LedgeButtonVariant.PRIMARY else LedgeButtonVariant.SECONDARY,
                        size = LedgeButtonSize.SMALL,
                        modifier = Modifier.testTag("dossier_wardrobe_btn")
                    )
                }
            }

            if (showWardrobePanel) {
                DossierSectionCard(
                    title = stringResource(R.string.dossier_wardrobe_title),
                    icon = AppIcons.Looks,
                    iconTint = MaishaKitTheme.tokens.brand.accent
                ) {
                    Text(
                        text = stringResource(R.string.dossier_wardrobe_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaishaKitTheme.tokens.inkSecondary
                    )
                    Text(
                        text = stringResource(R.string.dossier_wardrobe_outfit_section),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaishaKitTheme.tokens.inkPrimary
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WardrobeOutfitOption.entries
                            .filter { opt -> opt.style == null || isOutfitAllowedForAge(opt.style, character.age) }
                            .forEach { option ->
                                val selected = character.avatarConfig.outfitPresetId == option.presetId
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectOutfitPreset(option.presetId) },
                                    label = { Text(stringResource(option.labelRes)) }
                                )
                            }
                    }
                    Text(
                        text = stringResource(R.string.dossier_wardrobe_frame_section),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaishaKitTheme.tokens.inkPrimary
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CollectionsCatalog.PORTRAIT_FRAMES.forEach { spec ->
                            val isUnlocked = spec.id in unlockedFrameIds || spec.id == DailyStreakState.DEFAULT_FRAME_ID || spec.id == "frame_bronze"
                            val resId = remember(spec.titleKey) {
                                context.resources.getIdentifier(spec.titleKey, "string", context.packageName)
                            }
                            val frameLabel = if (resId != 0) context.getString(resId) else spec.id
                            FilterChip(
                                selected = spec.id == equippedFrameId,
                                enabled = isUnlocked,
                                onClick = { onSelectFrameAndPlate(spec.id, spec.id) },
                                label = { Text(frameLabel) }
                            )
                        }
                    }
                }
            }

            // Section 1: Financial Standing
            DossierSectionCard(
                title = "Financial Standing",
                icon = Icons.Rounded.AccountBalance,
                iconTint = StatMoney
            ) {
                // Credit Score Gauge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Credit Score",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaishaKitTheme.tokens.inkSecondary
                        )
                        Text(
                            text = "$creditScore",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = when (creditTier) {
                                CreditRatingTier.EXCELLENT -> MaishaKitTheme.tokens.positive.accent
                                CreditRatingTier.GOOD -> TealPrimary
                                CreditRatingTier.FAIR -> MaishaKitTheme.tokens.warning.accent
                                CreditRatingTier.POOR -> MaishaKitTheme.tokens.danger.accent
                            }
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = when (creditTier) {
                            CreditRatingTier.EXCELLENT -> MaishaKitTheme.tokens.positive.accent.copy(alpha = 0.14f)
                            CreditRatingTier.GOOD -> TealPrimary.copy(alpha = 0.14f)
                            CreditRatingTier.FAIR -> MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.14f)
                            CreditRatingTier.POOR -> MaishaKitTheme.tokens.danger.accent.copy(alpha = 0.14f)
                        }
                    ) {
                        Text(
                            text = creditTier.name,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = when (creditTier) {
                                CreditRatingTier.EXCELLENT -> MaishaKitTheme.tokens.positive.accent
                                CreditRatingTier.GOOD -> TealPrimary
                                CreditRatingTier.FAIR -> MaishaKitTheme.tokens.warning.accent
                                CreditRatingTier.POOR -> MaishaKitTheme.tokens.danger.accent
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                val scorePercent = ((creditScore.toFloat() - 300f) / 550f).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { scorePercent },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = when (creditTier) {
                        CreditRatingTier.EXCELLENT -> MaishaKitTheme.tokens.positive.accent
                        CreditRatingTier.GOOD -> TealPrimary
                        CreditRatingTier.FAIR -> MaishaKitTheme.tokens.warning.accent
                        CreditRatingTier.POOR -> MaishaKitTheme.tokens.danger.accent
                    },
                    trackColor = MaishaKitTheme.tokens.surfaceSunken
                )

                // Living Standard & Net Worth
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DossierMoneyItem(
                        label = stringResource(R.string.hud_net_worth),
                        amount = netWorth,
                        countryCode = character.countryCode,
                        modifier = Modifier.weight(1f)
                    )
                    DossierMoneyItem(
                        label = stringResource(R.string.hud_cash_on_hand),
                        amount = character.stats.money,
                        countryCode = character.countryCode,
                        usePositiveColor = character.stats.money >= 0,
                        modifier = Modifier.weight(1f)
                    )
                    DossierMetaItem(
                        label = "Living Tier",
                        value = character.lifestyle.livingStandard.name,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (character.finance.lifetimeRemittancesSent > 0) {
                    DossierMoneyItem(
                        label = "Remittances Sent",
                        amount = character.finance.lifetimeRemittancesSent,
                        countryCode = character.countryCode
                    )
                }
            }

            // Section 2: Core Life Stat Orbs (Enamel Glass Spheres matching Hero HUD)
            val prevHealthDelta = remember(character) {
                previousYearDeltaFor(character, StatType.HEALTH, character.stats.health)
            }
            val prevHappyDelta = remember(character) {
                previousYearDeltaFor(character, StatType.HAPPINESS, character.stats.happiness)
            }
            val prevSmartsDelta = remember(character) {
                previousYearDeltaFor(character, StatType.SMARTS, character.stats.smarts)
            }
            DossierSectionCard(
                title = stringResource(R.string.dossier_vitals_title),
                icon = AppIcons.Health,
                iconTint = MaishaKitTheme.tokens.positive.accent
            ) {
                StatOrbRow(
                    items = persistentListOf(
                        StatOrbData(
                            id = "dossier_health",
                            label = stringResource(R.string.life_stat_short_health),
                            value = character.stats.health,
                            icon = AppIcons.Health,
                            previousYearDelta = prevHealthDelta
                        ),
                        StatOrbData(
                            id = "dossier_happy",
                            label = stringResource(R.string.life_stat_short_happy),
                            value = character.stats.happiness,
                            icon = AppIcons.Happiness,
                            previousYearDelta = prevHappyDelta
                        ),
                        StatOrbData(
                            id = "dossier_smarts",
                            label = stringResource(R.string.life_stat_short_smarts),
                            value = character.stats.smarts,
                            icon = AppIcons.Smarts,
                            previousYearDelta = prevSmartsDelta
                        ),
                        StatOrbData(
                            id = "dossier_looks",
                            label = stringResource(R.string.life_stat_short_looks),
                            value = character.stats.looks,
                            icon = AppIcons.Looks
                        ),
                        StatOrbData(
                            id = "dossier_karma",
                            label = stringResource(R.string.stat_karma),
                            value = character.stats.karma,
                            icon = AppIcons.Longevity
                        )
                    ),
                    orbSize = 48.dp
                )
            }

            // Section 2: Moral & Community Standing
            DossierSectionCard(
                title = "Reputation & Moral Profile",
                icon = Icons.Rounded.Security,
                iconTint = MaishaKitTheme.tokens.warning.accent
            ) {
                StatOrbRow(
                    items = persistentListOf(
                        StatOrbData(
                            id = "dossier_moral_karma",
                            label = stringResource(R.string.stat_karma),
                            value = character.stats.karma,
                            icon = AppIcons.Longevity
                        ),
                        StatOrbData(
                            id = "dossier_moral_fame",
                            label = stringResource(R.string.label_fame_tier),
                            value = character.career.fame.toInt().coerceIn(0, 100),
                            icon = AppIcons.BrandSponsor
                        )
                    ),
                    orbSize = 52.dp
                )

                // Community Standing Tier
                val standing = character.socialEcosystem.currentStandingTier
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Community Standing",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaishaKitTheme.tokens.inkSecondary
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaishaKitTheme.tokens.surfaceSunken
                    ) {
                        Text(
                            text = standing.name.replace("_", " "),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaishaKitTheme.tokens.inkPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Section 3: Defining Traits
            DossierSectionCard(
                title = stringResource(R.string.dossier_traits_title),
                icon = AppIcons.MindBody,
                iconTint = MaishaKitTheme.tokens.warning.accent
            ) {
                if (character.traits.isEmpty()) {
                    Text(
                        text = stringResource(R.string.dossier_traits_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaishaKitTheme.tokens.inkSecondary
                    )
                } else {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        character.traits.distinctBy { it.uppercase() }.forEach { traitId ->
                            TagChip(
                                label = TraitUiHelper.traitDisplayName(traitId),
                                tone = TraitUiHelper.traitTone(traitId),
                                leadingIcon = TraitUiHelper.traitIcon(traitId)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        character.traits.distinctBy { it.uppercase() }.forEach { traitId ->
                            val desc = TraitUiHelper.traitDescription(traitId)
                            if (desc.isNotBlank()) {
                                Text(
                                    text = "${TraitUiHelper.traitDisplayName(traitId)}: $desc",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaishaKitTheme.tokens.inkSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Section 4: Aptitudes, Passion & Academics
            DossierSectionCard(
                title = "Talents & Education",
                icon = Icons.Rounded.School,
                iconTint = MaishaKitTheme.tokens.stats.smarts
            ) {
                val passion = character.education.passion()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DossierMetaItem(
                        label = stringResource(R.string.dossier_passion_label),
                        value = stringResource(TraitUiHelper.passionTrackRes(passion.track)),
                        modifier = Modifier.weight(1f)
                    )
                    StatusPill(
                        label = stringResource(TraitUiHelper.passionTierRes(passion.tier)),
                        tone = TraitUiHelper.passionTierTone(passion.tier)
                    )
                }
                LinearProgressIndicator(
                    progress = { (passion.score / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaishaKitTheme.tokens.warning.accent,
                    trackColor = MaishaKitTheme.tokens.surfaceSunken
                )
                val nextTier = PassionTier.entries.firstOrNull { it.rank == passion.tier.rank + 1 }
                Text(
                    text = if (nextTier != null) {
                        stringResource(
                            R.string.label_passion_progress_fmt,
                            passion.score,
                            stringResource(TraitUiHelper.passionTierRes(nextTier)),
                            nextTier.minScore
                        )
                    } else {
                        stringResource(R.string.label_passion_maxed)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaishaKitTheme.tokens.inkSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    DossierMetaItem(
                        label = "Childhood Aptitude",
                        value = stringResource(TraitUiHelper.passionTrackRes(character.education.childhoodAptitude))
                    )
                    DossierMetaItem(
                        label = "School Clique",
                        value = character.education.schoolClique.name.replace("_", " ")
                    )
                }
                DossierMetaItem(
                    label = "Education Stage",
                    value = character.education.stage.name.replace("_", " ")
                )
            }

            // Section 4: Law & Police Heat
            if (character.criminalRecord.heatLevel > 0 || character.criminalRecord.hasRecord) {
                DossierSectionCard(
                    title = "Underworld & Legal Profile",
                    icon = Icons.Rounded.Gavel,
                    iconTint = MaishaKitTheme.tokens.danger.accent
                ) {
                    StatBar(
                        label = "Police Heat",
                        value = character.criminalRecord.heatLevel,
                        icon = AppIcons.UnderworldHeat,
                        invertPolarity = true
                    )
                    DossierMetaItem(
                        label = "Arrests",
                        value = "${character.criminalRecord.timesArrested} Times"
                    )
                }
            }

            // Section 5: Loose Threads (spoiler-free delayed consequences pending future trigger)
            if (character.pendingEvents.isNotEmpty()) {
                val sortedThreads = remember(character.pendingEvents) {
                    character.pendingEvents.sortedBy { it.triggerAge }
                }
                val flavor = remember(character.countryCode) {
                    CountryCatalog.flavorFor(character.countryCode)
                }
                DossierSectionCard(
                    title = stringResource(R.string.dossier_loose_threads_title),
                    icon = AppIcons.Timeline,
                    iconTint = MaishaKitTheme.tokens.warning.accent
                ) {
                    Text(
                        text = stringResource(R.string.dossier_loose_threads_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaishaKitTheme.tokens.inkSecondary
                    )
                    sortedThreads.forEach { thread ->
                        val rawHint = thread.hint?.takeIf { it.isNotBlank() }
                        val resolvedHint = if (rawHint != null) {
                            FlavorInterpolator.interpolate(rawHint, character, flavor = flavor)
                        } else {
                            stringResource(R.string.dossier_loose_thread_default_hint)
                        }
                        val yearsOut = (thread.triggerAge - character.age).coerceAtLeast(0)
                        val horizonText = if (yearsOut <= 1) {
                            stringResource(R.string.dossier_loose_thread_soon)
                        } else {
                            stringResource(R.string.dossier_loose_thread_years_fmt, yearsOut)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = resolvedHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaishaKitTheme.tokens.inkPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            CompositionLocalProvider(LocalKitTokens provides LightMaishaKitTokens) {
                                StatusPill(
                                    label = horizonText,
                                    tone = Tone.WARM
                                )
                            }
                        }
                    }
                }
            }

            // Section 6: Consequence Flags
            if (character.education.consequenceFlags.isNotEmpty()) {
                DossierSectionCard(
                    title = "Active Life Flags",
                    icon = Icons.Rounded.EmojiEvents,
                    iconTint = TealPrimary
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        for (flag in character.education.consequenceFlags) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaishaKitTheme.tokens.surfaceSunken
                            ) {
                                Text(
                                    text = flag.replace("_", " "),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaishaKitTheme.tokens.inkPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
    }
}

@Composable
private fun DossierSectionCard(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.pastels.azure.container),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.azure.border)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaishaKitTheme.tokens.inkPrimary
                )
            }
            content()
        }
    }
}

@Composable
private fun DossierMoneyItem(
    label: String,
    amount: Int,
    countryCode: String,
    modifier: Modifier = Modifier,
    usePositiveColor: Boolean = false
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaishaKitTheme.tokens.inkTertiary,
            fontSize = 10.sp
        )
        MoneyText(
            amount = amount,
            countryCode = countryCode,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            usePositiveColor = usePositiveColor,
            enableSparkle = false
        )
    }
}

@Composable
private fun DossierMetaItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaishaKitTheme.tokens.inkTertiary,
            fontSize = 10.sp
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaishaKitTheme.tokens.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
