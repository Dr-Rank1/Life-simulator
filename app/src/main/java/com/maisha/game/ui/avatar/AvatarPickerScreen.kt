// app/src/main/java/com/maisha/game/ui/avatar/AvatarPickerScreen.kt (modified — Prompt 26: all options + hair previews + facialFeature)
package com.maisha.game.ui.avatar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.data.model.Gender
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.AvatarConfig
import com.maisha.game.data.model.EyewearStyle
import com.maisha.game.data.model.FacialHairStyle
import com.maisha.game.ui.theme.AvatarPalettes
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.TealPrimary

private val skinSwatches = AvatarPalettes.skinTones
private val hairSwatches = AvatarPalettes.hairColors
private val outfitSwatches = AvatarPalettes.outfitColors

private enum class AvatarStep(val title: String) {
    FACE("Face"),
    TONE("Tone & Hair"),
    OUTFIT("Outfit"),
    DETAILS("Details"),
    ACCESSORY("Accessory")
}

@Composable
fun AvatarPickerScreen(
    avatarConfig: AvatarConfig,
    gender: Gender,
    isSaving: Boolean,
    onAvatarChange: (AvatarConfig) -> Unit,
    onContinueToStats: () -> Unit
) {
    // DiceBear faces need a stable seed so the face reacts to gender + the limited appearance controls
    // this page exposes (skin tone, facial hair, eyewear).
    val diceSeed = remember(avatarConfig, gender) {
        "${gender.name}-skin${avatarConfig.skinTone}-beard${avatarConfig.facialHair?.name ?: "none"}-glasses${avatarConfig.eyewear?.name ?: "none"}"
    }
    val previewAge = 0 // newborn face (matching CharacterCreation start age)
    Column(
        modifier = Modifier
            .fillMaxSize()
            // Parchment canvas so this matches the rest of the life-sim chrome.
            .background(MaishaKitTheme.tokens.canvas)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.avatar_picker_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaishaKitTheme.tokens.inkPrimary
        )
        Text(
            text = stringResource(R.string.avatar_picker_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaishaKitTheme.tokens.inkPrimary.copy(alpha = 0.7f)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.pastels.azure.container),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.azure.border)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                com.maisha.game.ui.components.FadingCardArtwork(
                    drawableName = "img_onboarding_welcome",
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(width = 136.dp, height = 112.dp),
                    maxAlpha = 0.22f,
                    scale = 1.15f
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AvatarImage(
                        config = avatarConfig,
                        size = 160.dp,
                        age = previewAge,
                        useDiceBear = false,
                        seed = diceSeed
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        SwatchRow(
            label = stringResource(R.string.avatar_skin_tone),
            count = AvatarConfig.SKIN_TONE_COUNT,
            selected = avatarConfig.skinTone,
            colors = skinSwatches,
            onSelect = { onAvatarChange(avatarConfig.copy(skinTone = it)) }
        )
        Spacer(modifier = Modifier.height(12.dp))
        OptionalEnumRow(
            label = stringResource(R.string.avatar_facial_hair),
            noneLabel = stringResource(R.string.avatar_none),
            options = FacialHairStyle.entries,
            selected = avatarConfig.facialHair,
            labelFor = { facialHairLabel(it) },
            onSelect = { onAvatarChange(avatarConfig.copy(facialHair = it)) }
        )
        Spacer(modifier = Modifier.height(12.dp))
        OptionalEnumRow(
            label = stringResource(R.string.avatar_eyewear),
            noneLabel = stringResource(R.string.avatar_none),
            options = EyewearStyle.entries,
            selected = avatarConfig.eyewear,
            labelFor = { eyewearLabel(it) },
            onSelect = { onAvatarChange(avatarConfig.copy(eyewear = it)) }
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onContinueToStats,
            enabled = !isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaishaKitTheme.tokens.warning.accent, contentColor = MaishaKitTheme.tokens.inkPrimary)
        ) {
            Text(
                text = if (isSaving) stringResource(R.string.btn_starting) else "Customize stats",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HairStyleRow(
    label: String,
    avatarConfig: AvatarConfig,
    previewAge: Int,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaishaKitTheme.tokens.inkPrimary
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(AvatarConfig.HAIR_STYLE_COUNT) { index ->
                val selected = index == avatarConfig.hairStyle
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaishaKitTheme.tokens.warning.accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                            shape = CircleShape
                        )
                        .background(MaishaKitTheme.tokens.surface)
                        .clickable { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    AvatarImage(
                        config = avatarConfig.copy(hairStyle = index),
                        size = 34.dp,
                        age = previewAge.coerceAtLeast(8),
                        expression = Expression.NEUTRAL,
                        useDiceBear = false
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> OptionalEnumRow(
    label: String,
    noneLabel: String,
    options: List<T>,
    selected: T?,
    labelFor: @Composable (T) -> String,
    onSelect: (T?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaishaKitTheme.tokens.inkPrimary
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text(noneLabel, color = MaishaKitTheme.tokens.inkPrimary) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaishaKitTheme.tokens.pastels.honey.container,
                    labelColor = MaishaKitTheme.tokens.inkPrimary.copy(alpha = 0.8f),
                    selectedContainerColor = MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.24f),
                    selectedLabelColor = MaishaKitTheme.tokens.inkPrimary
                )
            )
            options.forEach { option ->
                FilterChip(
                    selected = selected == option,
                    onClick = { onSelect(option) },
                    label = { Text(labelFor(option), color = MaishaKitTheme.tokens.inkPrimary) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaishaKitTheme.tokens.pastels.honey.container,
                        labelColor = MaishaKitTheme.tokens.inkPrimary.copy(alpha = 0.8f),
                        selectedContainerColor = MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.24f),
                        selectedLabelColor = MaishaKitTheme.tokens.inkPrimary
                    )
                )
            }
        }
    }
}

@Composable
private fun facialHairLabel(style: FacialHairStyle): String = when (style) {
    FacialHairStyle.STUBBLE -> stringResource(R.string.facial_hair_stubble)
    FacialHairStyle.MUSTACHE -> stringResource(R.string.facial_hair_mustache)
    FacialHairStyle.BEARD -> stringResource(R.string.facial_hair_beard)
    FacialHairStyle.GOATEE -> stringResource(R.string.facial_hair_goatee)
}

@Composable
private fun eyewearLabel(style: EyewearStyle): String = when (style) {
    EyewearStyle.GLASSES -> stringResource(R.string.eyewear_glasses)
    EyewearStyle.SUNGLASSES -> stringResource(R.string.eyewear_sunglasses)
    EyewearStyle.READING_GLASSES -> stringResource(R.string.eyewear_reading_glasses)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OptionalFeatureRow(
    label: String,
    noneLabel: String,
    count: Int,
    selected: Int?,
    onSelect: (Int?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaishaKitTheme.tokens.inkPrimary
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text(noneLabel, color = MaishaKitTheme.tokens.inkPrimary) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaishaKitTheme.tokens.pastels.honey.container,
                    labelColor = MaishaKitTheme.tokens.inkPrimary.copy(alpha = 0.8f),
                    selectedContainerColor = MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.24f),
                    selectedLabelColor = MaishaKitTheme.tokens.inkPrimary
                )
            )
            repeat(count) { index ->
                FilterChip(
                    selected = selected == index,
                    onClick = { onSelect(index) },
                    label = { Text("${index + 1}", color = MaishaKitTheme.tokens.inkPrimary) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaishaKitTheme.tokens.pastels.honey.container,
                        labelColor = MaishaKitTheme.tokens.inkPrimary.copy(alpha = 0.8f),
                        selectedContainerColor = MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.24f),
                        selectedLabelColor = MaishaKitTheme.tokens.inkPrimary
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SwatchRow(
    label: String,
    count: Int,
    selected: Int,
    colors: List<Color>? = null,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaishaKitTheme.tokens.inkPrimary
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(count) { index ->
                val swatchColor = colors?.getOrNull(index) ?: TealPrimary.copy(alpha = 0.4f + index * 0.15f)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                        .border(
                            width = if (index == selected) 3.dp else 1.dp,
                            color = if (index == selected) MaishaKitTheme.tokens.warning.accent else Color.Transparent,
                            shape = CircleShape
                        )
                        .clickable { onSelect(index) }
                )
            }
        }
    }
}
