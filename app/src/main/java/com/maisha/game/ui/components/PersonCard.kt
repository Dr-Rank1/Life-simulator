package com.maisha.game.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maisha.game.ui.theme.LocalReducedMotion
import com.maisha.game.ui.theme.LottieHeartBurst
import com.maisha.game.ui.theme.celebrationPop
import com.maisha.game.ui.theme.staggeredEntrance
import com.maisha.game.R
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.AvatarOutfitStyle
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.Person
import com.maisha.game.data.model.RelationType
import com.maisha.game.data.model.RelationshipTier
import com.maisha.game.data.model.relationshipTierFor
import com.maisha.game.domain.InteractionType
import com.maisha.game.ui.avatar.AvatarImage
import com.maisha.game.ui.avatar.ExpressionResolver
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.statThresholdTone
import com.maisha.game.ui.theme.AmberWarning
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.CrimsonDanger
import com.maisha.game.ui.theme.EmeraldCash
import com.maisha.game.ui.theme.LightMaishaKitTokens
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.RoyalIndigo
import com.maisha.game.ui.theme.StatLooks
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.TealPrimary
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.icons.rounded.ChevronRight

/**
 * Geometric monogram avatar badge generator (strictly no faces or emojis).
 */
fun getPersonInitials(name: String): String {
    val clean = name.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
    return when {
        clean.isEmpty() -> "?"
        clean.size == 1 -> clean[0].take(2).uppercase()
        else -> "${clean[0].first()}${clean[1].first()}".uppercase()
    }
}

/**
 * Semantic accent color for relationship roles (kept for backwards compatibility).
 */
fun relationColor(relation: RelationType): Color = when (relation) {
    RelationType.SPOUSE -> RoyalIndigo
    RelationType.MOTHER, RelationType.FATHER -> TealPrimary
    RelationType.SIBLING -> AmberWarning
    RelationType.CHILD -> StatLooks
    RelationType.GRANDCHILD -> EmeraldCash
    RelationType.FRIEND -> TealPrimary
    RelationType.BEST_FRIEND -> AmberWarning
    RelationType.ENEMY -> CrimsonDanger
}

/**
 * Personality trait badge resolution based on NPC stats.
 */
fun personTrait(person: Person): Pair<String, Color> = when {
    person.crazy >= 70 -> "VOLATILE" to CrimsonDanger
    person.crazy <= 30 -> "CALM" to EmeraldCash
    person.stats.smarts >= 75 -> "GENIUS" to RoyalIndigo
    person.stats.happiness >= 75 -> "CHEERFUL" to AmberWarning
    else -> "BALANCED" to LightMaishaKitTokens.inkSecondary
}

/**
 * Tactile drill-down list row for NPCs in the Family & Circle screen.
 * Uses [LedgeCard] + [MaishaKitTheme.tokens] for Light & Dark theme parity, cached list avatar
 * bitmaps via prompt 4's [AvatarBitmapCache], bond meter, and minimum 48dp accessible hit area.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonCard(
    person: Person,
    relationLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    playerCountryCode: String? = null,
    insideContainer: Boolean = false,
    onQuickAction: ((InteractionType) -> Unit)? = null
) {
    val tokens = MaishaKitTheme.tokens
    val tier = remember(person.id, person.relationshipLevel) {
        relationshipTierFor(person.relationshipLevel)
    }
    val tierLabel = rememberRelationshipTierLabel(tier)
    val ageLabel = stringResource(R.string.format_age, person.age)
    val cardDescription = stringResource(
        R.string.content_desc_person_card,
        person.name,
        tierLabel,
        ageLabel
    )

    val roleTone = if (person.alive) relationSemanticTone(person.relation) else Tone.MUTED
    val roleColors = tokens.resolve(roleTone)
    val traitSpec = personalityTagSpecs(person).first()
    val personMood = remember(person.alive, person.relationshipLevel, person.crazy, person.stats.happiness) {
        if (person.alive) {
            ExpressionResolver.resolvePersonExpression(person)
        } else {
            Expression.NEUTRAL
        }
    }

    val bondLevel = person.relationshipLevel.coerceIn(0, 100)
    val bondTone = statThresholdTone(bondLevel)
    val bondColors = tokens.resolve(bondTone)
    val reducedMotion = LocalReducedMotion.current
    val animatedBondFraction by animateFloatAsState(
        targetValue = bondLevel / 100f,
        animationSpec = if (reducedMotion) snap() else spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "personBondFill"
    )
    var quickBondBurstNonce by remember(person.id) { mutableIntStateOf(0) }

    val canQuickBond = person.alive && onQuickAction != null &&
        InteractionType.SPEND_TIME.name !in person.interactedTypesThisYear

    Column(
        modifier = modifier
            .fillMaxWidth()
            .staggeredEntrance(index = (person.id.hashCode() and 3), triggerKey = person.id)
            .clip(RoundedCornerShape(12.dp))
            .background(if (!person.alive) tokens.surfaceSunken.copy(alpha = 0.35f) else Color.Transparent)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = cardDescription
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DualRingBondAvatarFrame(
                bondLevel = bondLevel,
                roleTone = roleTone,
                mood = personMood,
                size = 50.dp,
                ringWidth = 2.5.dp,
                alpha = if (person.alive) 1f else 0.55f
            ) {
                PersonAvatar(
                    avatarConfig = person.avatarConfig,
                    size = 42,
                    age = person.age,
                    expression = personMood,
                    hideFromAccessibility = true,
                    seed = person.id,
                    useCachedBitmap = true
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!playerCountryCode.isNullOrBlank() && person.countryCode != playerCountryCode) {
                        CountryFlag(countryCode = person.countryCode, size = 14.dp)
                    }
                    Text(
                        text = person.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (person.alive) tokens.inkPrimary else tokens.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    when {
                        !person.alive -> Icon(
                            imageVector = AppIcons.PastMarker,
                            contentDescription = null,
                            tint = tokens.inkTertiary,
                            modifier = Modifier.size(14.dp)
                        )
                        person.relation == RelationType.BEST_FRIEND -> Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = tokens.warm.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        person.relation == RelationType.ENEMY -> Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = tokens.danger.accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatusPill(
                        label = relationLabel,
                        tone = roleTone
                    )
                    StickerPersonalityTag(
                        label = if (!person.alive) {
                            stringResource(R.string.person_deceased_badge)
                        } else {
                            traitSpec.label
                        },
                        tone = if (!person.alive) Tone.MUTED else traitSpec.tone,
                        leadingIcon = if (person.alive) traitSpec.icon else AppIcons.PastMarker,
                        tiltDegrees = if (!person.alive) 0f else if ((person.id.hashCode() and 1) == 0) -1.5f else 1.5f
                    )
                }

                val occupationPart = if (person.occupation.isNotBlank() && person.occupation != "Unemployed") {
                    " · ${person.occupation}"
                } else ""
                Text(
                    text = "$ageLabel$occupationPart",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (person.alive) {
                    DramaFlameGauge(
                        drama = person.crazy,
                        size = 18.dp
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.width(46.dp)
                ) {
                    Text(
                        text = "$bondLevel%",
                        style = TabularFigures.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = bondColors.accent
                        ),
                        maxLines = 1,
                        modifier = Modifier.celebrationPop(triggerKey = bondLevel, peakScale = 1.18f, hopDp = 3f)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(tokens.surfaceSunken)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedBondFraction.coerceIn(0f, 1f))
                                .clip(RoundedCornerShape(99.dp))
                                .background(bondColors.accent)
                        )
                    }
                }

                Box(contentAlignment = Alignment.Center) {
                    LottieHeartBurst(
                        triggerKey = quickBondBurstNonce,
                        modifier = Modifier.size(48.dp)
                    )
                    if (canQuickBond) {
                        IconButton(
                            onClick = {
                                quickBondBurstNonce++
                                onQuickAction?.invoke(InteractionType.SPEND_TIME)
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(tokens.positive.container)
                        ) {
                            Icon(
                                imageVector = AppIcons.Happiness,
                                contentDescription = stringResource(R.string.btn_spend_time),
                                tint = tokens.positive.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = tokens.inkTertiary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        HorizontalDivider(
            thickness = 0.75.dp,
            color = tokens.hairline.copy(alpha = 0.55f),
            modifier = Modifier.padding(start = 70.dp, end = 8.dp)
        )
    }
}

@Composable
private fun rememberRelationshipTierLabel(tier: RelationshipTier): String = when (tier) {
    RelationshipTier.ESTRANGED -> stringResource(R.string.tier_estranged)
    RelationshipTier.DISTANT -> stringResource(R.string.tier_distant)
    RelationshipTier.COOL -> stringResource(R.string.tier_cool)
    RelationshipTier.FRIENDLY -> stringResource(R.string.tier_friendly)
    RelationshipTier.CLOSE -> stringResource(R.string.tier_close)
    RelationshipTier.INSEPARABLE -> stringResource(R.string.tier_inseparable)
}

/**
 * Geometric monogram avatar for NPCs (zero faces, zero emojis).
 */
@Composable
fun PersonAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Int = 40,
    relation: RelationType = RelationType.FRIEND
) {
    val initials = getPersonInitials(name)
    val tokens = MaishaKitTheme.tokens
    val toneColors = tokens.resolve(relationSemanticTone(relation))

    Box(
        modifier = modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size / 4).dp))
            .background(toneColors.container)
            .border(1.dp, toneColors.border, RoundedCornerShape((size / 4).dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = TabularFigures.copy(
                fontSize = (size * 0.35f).sp,
                fontWeight = FontWeight.Bold,
                color = toneColors.accent
            )
        )
    }
}

/**
 * Overload for [PersonAvatar] taking [AvatarConfig], backed by [AvatarImage].
 */
@Composable
fun PersonAvatar(
    avatarConfig: AvatarConfig,
    modifier: Modifier = Modifier,
    size: Int = 40,
    age: Int = 18,
    expression: Expression = Expression.NEUTRAL,
    forPlayerCharacter: Boolean = false,
    hideFromAccessibility: Boolean = false,
    seed: String? = null,
    useCachedBitmap: Boolean = false,
    frameId: String? = null,
    ambientTint: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Transparent,
    outfitStyle: AvatarOutfitStyle? = null,
    countryCode: String = "KE",
    backgroundPlateId: String? = null,
    generationNumber: Int = 1,
    animateHero: Boolean = false,
    statReactionNonce: Int = 0,
    statReactionPositive: Boolean? = null
) {
    AvatarImage(
        config = avatarConfig,
        size = size.dp,
        modifier = modifier,
        age = age,
        expression = expression,
        forPlayerCharacter = forPlayerCharacter,
        hideFromAccessibility = hideFromAccessibility,
        seed = seed,
        useCachedBitmap = useCachedBitmap,
        frameId = frameId,
        ambientTint = ambientTint,
        outfitStyle = outfitStyle,
        countryCode = countryCode,
        backgroundPlateId = backgroundPlateId,
        generationNumber = generationNumber,
        animateHero = animateHero,
        statReactionNonce = statReactionNonce,
        statReactionPositive = statReactionPositive
    )
}
