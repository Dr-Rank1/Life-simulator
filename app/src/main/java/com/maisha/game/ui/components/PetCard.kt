// app/src/main/java/com/maisha/game/ui/components/PetCard.kt
package com.maisha.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.model.Pet
import com.maisha.game.data.model.PetSpecies
import com.maisha.game.ui.kit.LedgeCard
import com.maisha.game.ui.kit.LedgeCardVariant
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.kit.statThresholdTone
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.icons.rounded.Pets
import androidx.compose.material.icons.Icons

internal fun petSpeciesTone(species: PetSpecies): Tone = when (species) {
    PetSpecies.DOG -> Tone.INFO
    PetSpecies.CAT -> Tone.WARM
    PetSpecies.BIRD -> Tone.BRAND
    PetSpecies.FISH -> Tone.NEUTRAL
    PetSpecies.EXOTIC -> Tone.POSITIVE
}

@Composable
fun PetCard(
    pet: Pet,
    speciesLabel: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val tokens = MaishaKitTheme.tokens
    val tone = petSpeciesTone(pet.species)
    val toneColors = tokens.resolve(tone)

    LedgeCard(
        modifier = modifier.fillMaxWidth(),
        variant = LedgeCardVariant.TINTED,
        tone = tone,
        hasLedge = onClick != null,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick,
        contentDescription = "${pet.name}, $speciesLabel"
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(toneColors.container)
                    .border(BorderStroke(1.5.dp, toneColors.accent), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Pets,
                    contentDescription = null,
                    tint = toneColors.accent,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = pet.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(label = speciesLabel, tone = tone)
                    Text(
                        text = stringResource(R.string.format_pet_bond, pet.relationshipLevel),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = stringResource(R.string.format_age, pet.age),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.inkPrimary
                )
                StatusPill(
                    label = stringResource(R.string.format_pet_health, pet.health),
                    tone = statThresholdTone(pet.health)
                )
            }
        }
    }
}
