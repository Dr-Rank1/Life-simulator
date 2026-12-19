// app/src/main/java/com/maisha/game/ui/summary/HeirSelectionScreen.kt
package com.maisha.game.ui.summary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.maisha.game.R
import com.maisha.game.data.model.Expression
import com.maisha.game.data.model.Person
import com.maisha.game.domain.HeirCandidatePreview
import com.maisha.game.feedback.HapticType
import com.maisha.game.ui.avatar.ProceduralAvatarPortrait
import com.maisha.game.ui.components.ConfirmActionDialog
import com.maisha.game.ui.components.ConfirmSeverity
import com.maisha.game.ui.components.FadingCardArtwork
import com.maisha.game.ui.feedback.LocalFeedbackManager
import com.maisha.game.ui.theme.AmberWarning
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.EmeraldCash
import com.maisha.game.ui.theme.RoyalIndigo
import com.maisha.game.ui.theme.StatHealth
import com.maisha.game.ui.theme.StatSmarts
import com.maisha.game.ui.theme.TabularFigures
import com.maisha.game.ui.theme.TealPrimary
import com.maisha.game.util.formatMoney
import com.valentinilk.shimmer.shimmer
import com.maisha.game.ui.theme.MaishaKitTheme

/**
 * Dramatic dynasty heir succession dialog.
 * Presents surviving adult children as selectable heir cards displaying procedural avatars,
 * age, relationship bond, dominant traits, 4-stat meters, and inherited wealth/estate share.
 */
@Composable
fun HeirSelectionDialog(
    heirs: List<Person>,
    slotNumber: Int,
    selectedHeir: Person?,
    showConfirmation: Boolean,
    heirPreviews: List<HeirCandidatePreview> = emptyList(),
    deceasedName: String? = null,
    legacyStamp: String? = null,
    epitaphText: String? = null,
    onHeirSelected: (Person) -> Unit,
    onConfirmContinue: () -> Unit,
    onDismissConfirmation: () -> Unit,
    onDismiss: () -> Unit
) {
    if (showConfirmation && selectedHeir != null) {
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_legacy_confirm_title),
            description = stringResource(
                R.string.dialog_legacy_confirm_body,
                selectedHeir.name,
                slotNumber
            ),
            confirmLabel = stringResource(R.string.btn_continue_legacy),
            severity = ConfirmSeverity.NEUTRAL,
            onConfirm = onConfirmContinue,
            onDismiss = onDismissConfirmation
        )
        return
    }

    // Build or align heir candidate previews
    val candidatePreviews = if (heirPreviews.isNotEmpty()) {
        heirPreviews
    } else {
        heirs.map { heir ->
            HeirCandidatePreview(
                heir = heir,
                inheritanceCash = 0,
                estateSharePercent = 0,
                relationshipLevel = heir.relationshipLevel
            )
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .heightIn(max = 660.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.surface),
            border = BorderStroke(1.5.dp, MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.5f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Banner: Dynasty Succession
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.2f))
                            .border(1.dp, MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.HeirCrown,
                            contentDescription = null,
                            tint = MaishaKitTheme.tokens.warning.accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.heir_dynasty_succession),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaishaKitTheme.tokens.warning.accent
                        )
                        Text(
                            text = stringResource(R.string.heir_selection_subtitle, slotNumber),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaishaKitTheme.tokens.inkSecondary
                        )
                    }
                }

                // Deceased Torch Carrying Card
                if (!deceasedName.isNullOrBlank()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaishaKitTheme.tokens.pastels.honey.container),
                        border = BorderStroke(1.dp, MaishaKitTheme.tokens.pastels.honey.border)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (!legacyStamp.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = legacyStamp,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaishaKitTheme.tokens.warning.accent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.heir_torch_carrying, deceasedName),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaishaKitTheme.tokens.inkPrimary
                            )
                            if (!epitaphText.isNullOrBlank()) {
                                Text(
                                    text = "\"$epitaphText\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontStyle = FontStyle.Italic,
                                    color = MaishaKitTheme.tokens.inkSecondary
                                )
                            }
                        }
                    }
                }

                // Scrollable List of Rich Heir Dossier Cards
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                ) {
                    items(candidatePreviews, key = { it.heir.id }) { preview ->
                        HeirDossierCard(
                            preview = preview,
                            onSelect = { onHeirSelected(preview.heir) }
                        )
                    }
                }

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaishaKitTheme.tokens.surfaceElevated,
                        contentColor = MaishaKitTheme.tokens.inkSecondary
                    ),
                    border = BorderStroke(1.dp, MaishaKitTheme.tokens.hairline)
                ) {
                    Text(
                        text = stringResource(R.string.btn_cancel),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaishaKitTheme.tokens.inkSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun HeirDossierCard(
    preview: HeirCandidatePreview,
    onSelect: () -> Unit
) {
    val heir = preview.heir
    val view = LocalView.current
    val feedbackManager = runCatching { LocalFeedbackManager.current }.getOrNull()

    val expression = when {
        preview.relationshipLevel >= 70 -> Expression.HAPPY
        preview.relationshipLevel <= 35 -> Expression.SAD
        else -> Expression.NEUTRAL
    }

    val dominantTraitRes = when (preview.dominantTraitKey) {
        "heir_trait_eldest" -> R.string.heir_trait_eldest
        "heir_trait_scholar" -> R.string.heir_trait_scholar
        "heir_trait_charismatic" -> R.string.heir_trait_charismatic
        "heir_trait_athletic" -> R.string.heir_trait_athletic
        "heir_trait_optimist" -> R.string.heir_trait_optimist
        "heir_trait_prosperous" -> R.string.heir_trait_prosperous
        "heir_trait_balanced" -> R.string.heir_trait_balanced
        else -> null
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                onSelect()
            }
            .semantics { role = Role.Button },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (preview.isPrimaryBeneficiary) MaishaKitTheme.tokens.pastels.mint.container else MaishaKitTheme.tokens.pastels.azure.container
        ),
        border = BorderStroke(
            1.2.dp,
            if (preview.isPrimaryBeneficiary) MaishaKitTheme.tokens.pastels.mint.border else MaishaKitTheme.tokens.pastels.azure.border
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            FadingCardArtwork(
                drawableName = "img_achievement_family",
                maxAlpha = 0.20f,
                scale = 1.12f,
                leftFadeEndFraction = 0.45f,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(width = 132.dp, height = 104.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            // Identity Row: Procedural Avatar + Name/Age + Select CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Procedural Vector Portrait Medallion
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaishaKitTheme.tokens.surface)
                        .border(1.5.dp, MaishaKitTheme.tokens.warning.accent, CircleShape)
                ) {
                    ProceduralAvatarPortrait(
                        config = heir.avatarConfig,
                        age = heir.age,
                        expression = expression,
                        useCachedBitmap = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Heir identity
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = heir.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaishaKitTheme.tokens.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = "${stringResource(R.string.format_age, heir.age)} · ${heir.occupation}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaishaKitTheme.tokens.inkSecondary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    // Dominant Trait Pill
                    dominantTraitRes?.let { traitStringRes ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = RoyalIndigo.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, RoyalIndigo.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = stringResource(traitStringRes),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = RoyalIndigo,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Select Heir CTA Button
                Button(
                    onClick = {
                        feedbackManager?.triggerHaptic(view, HapticType.LIGHT_TAP)
                        onSelect()
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaishaKitTheme.tokens.warning.accent,
                        contentColor = Color.Black
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.HeirCrown,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.btn_choose_heir_action),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Relationship Bond Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Relationship,
                    contentDescription = null,
                    tint = MaishaKitTheme.tokens.stats.relationship,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(R.string.heir_relationship_bond, preview.relationshipLevel),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaishaKitTheme.tokens.inkSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.width(105.dp)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(MaishaKitTheme.tokens.surfaceSunken)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth((preview.relationshipLevel / 100f).coerceIn(0f, 1f))
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaishaKitTheme.tokens.stats.relationship)
                    )
                }
            }

            // Core 4-Stats Micro-Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HeirStatMicroPill(
                    name = stringResource(R.string.stat_smarts),
                    value = heir.stats.smarts,
                    color = StatSmarts,
                    modifier = Modifier.weight(1f)
                )
                HeirStatMicroPill(
                    name = stringResource(R.string.stat_health),
                    value = heir.stats.health,
                    color = StatHealth,
                    modifier = Modifier.weight(1f)
                )
                HeirStatMicroPill(
                    name = stringResource(R.string.stat_looks),
                    value = heir.stats.looks,
                    color = MaishaKitTheme.tokens.stats.karma,
                    modifier = Modifier.weight(1f)
                )
                HeirStatMicroPill(
                    name = stringResource(R.string.stat_happiness),
                    value = heir.stats.happiness,
                    color = AmberWarning,
                    modifier = Modifier.weight(1f)
                )
            }

            // Inheritance Share & Estate Tag Pill
            if (preview.inheritanceCash > 0 || preview.estateSharePercent > 0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, MaishaKitTheme.tokens.warning.accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Money,
                                contentDescription = null,
                                tint = MaishaKitTheme.tokens.warning.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(
                                    R.string.heir_inheritance_share,
                                    formatMoney(preview.inheritanceCash, heir.countryCode),
                                    preview.estateSharePercent
                                ),
                                style = TabularFigures.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaishaKitTheme.tokens.inkPrimary
                                )
                            )
                        }

                        if (preview.inheritedBusinessesCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaishaKitTheme.tokens.positive.container,
                                border = BorderStroke(1.dp, EmeraldCash.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = stringResource(R.string.heir_inherited_businesses, preview.inheritedBusinessesCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldCash,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (preview.isPrimaryBeneficiary) {
                            Surface(
                                modifier = Modifier.shimmer(),
                                shape = RoundedCornerShape(6.dp),
                                color = TealPrimary.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = stringResource(R.string.heir_successor_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TealPrimary,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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

@Composable
private fun HeirStatMicroPill(
    name: String,
    value: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaishaKitTheme.tokens.surface,
        border = BorderStroke(1.dp, MaishaKitTheme.tokens.hairline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.labelSmall,
                color = MaishaKitTheme.tokens.inkSecondary,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$value%",
                style = TabularFigures.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            )
        }
    }
}
