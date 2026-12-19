// app/src/main/java/com/maisha/game/ui/components/PetDetailSheet.kt
package com.maisha.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.model.Pet
import com.maisha.game.domain.PetCareAction
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.SectionHeader
import com.maisha.game.ui.kit.SheetScaffoldContent
import com.maisha.game.ui.kit.StatBar
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.icons.rounded.Fastfood
import com.maisha.game.ui.theme.icons.rounded.Healing
import com.maisha.game.ui.theme.icons.rounded.Pets
import com.maisha.game.ui.theme.icons.rounded.SportsEsports
import com.maisha.game.util.formatMoney

@Composable
fun PetDetailSheet(
    pet: Pet,
    speciesLabel: String,
    playerCountryCode: String,
    playerMoney: Int,
    feedCost: Int,
    vetCost: Int,
    onCare: (PetCareAction) -> Unit,
    onDismiss: () -> Unit = {}
) {
    val tokens = MaishaKitTheme.tokens
    val speciesTone = petSpeciesTone(pet.species)
    val toneColors = tokens.resolve(speciesTone)

    SheetScaffoldContent(
        title = pet.name,
        subtitle = "$speciesLabel · ${stringResource(R.string.format_age, pet.age)}",
        leadingIcon = Icons.Rounded.Pets,
        tone = speciesTone,
        context = com.maisha.game.ui.theme.MaishaContext.FAMILY,
        onDismiss = onDismiss
    ) {
        LedgeCard(
            variant = LedgeCardVariant.TINTED,
            tone = speciesTone,
            hasLedge = true,
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(toneColors.container)
                            .border(2.dp, toneColors.accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pets,
                            contentDescription = null,
                            tint = toneColors.accent,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusPill(label = speciesLabel, tone = speciesTone)
                        Text(
                            text = stringResource(R.string.format_age, pet.age),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.inkSecondary
                        )
                    }
                }

                StatBar(
                    label = stringResource(R.string.stat_pet_bond),
                    value = pet.relationshipLevel,
                    icon = AppIcons.Relationship
                )
                StatBar(
                    label = stringResource(R.string.stat_health),
                    value = pet.health,
                    icon = AppIcons.Health
                )
            }
        }

        SectionHeader(
            title = stringResource(R.string.section_pet_care),
            icon = AppIcons.AdoptionPets,
            tone = speciesTone
        )

        PetCareTile(
            title = if (pet.playedThisYear) stringResource(R.string.btn_play_pet_done) else stringResource(R.string.btn_play_pet),
            icon = Icons.Rounded.SportsEsports,
            tone = Tone.INFO,
            costLabel = stringResource(R.string.tile_cost_free),
            isDone = pet.playedThisYear,
            enabled = !pet.playedThisYear,
            onClick = { onCare(PetCareAction.PLAY) }
        )

        val feedAffordable = playerMoney >= feedCost
        PetCareTile(
            title = stringResource(R.string.btn_feed_pet, formatMoney(feedCost, playerCountryCode)),
            icon = Icons.Rounded.Fastfood,
            tone = Tone.WARM,
            costLabel = formatMoney(feedCost, playerCountryCode),
            isDone = false,
            enabled = feedAffordable,
            onClick = { onCare(PetCareAction.FEED) }
        )

        val vetAffordable = playerMoney >= vetCost
        PetCareTile(
            title = if (pet.caredThisYear) stringResource(R.string.btn_vet_pet_done) else stringResource(R.string.btn_vet_pet, formatMoney(vetCost, playerCountryCode)),
            icon = Icons.Rounded.Healing,
            tone = Tone.DANGER,
            costLabel = formatMoney(vetCost, playerCountryCode),
            isDone = pet.caredThisYear,
            enabled = !pet.caredThisYear && vetAffordable,
            onClick = { onCare(PetCareAction.VET) }
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun PetCareTile(
    title: String,
    icon: ImageVector,
    tone: Tone,
    costLabel: String,
    isDone: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val active = enabled && !isDone
    val effectiveTone = if (active) tone else Tone.MUTED
    val toneColors = tokens.resolve(effectiveTone)

    LedgeCard(
        modifier = Modifier.fillMaxWidth(),
        variant = if (active) LedgeCardVariant.TINTED else LedgeCardVariant.SUNKEN,
        tone = effectiveTone,
        hasLedge = active,
        contentPadding = PaddingValues(12.dp),
        onClick = onClick,
        enabled = active,
        contentDescription = title
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(toneColors.container)
                    .border(BorderStroke(1.dp, toneColors.border), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) toneColors.accent else tokens.inkTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (active) tokens.inkPrimary else tokens.inkTertiary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isDone) stringResource(R.string.person_action_cooldown) else costLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isDone -> tokens.warning.onContainer
                        enabled -> tokens.positive.onContainer
                        else -> tokens.danger.onContainer
                    },
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
