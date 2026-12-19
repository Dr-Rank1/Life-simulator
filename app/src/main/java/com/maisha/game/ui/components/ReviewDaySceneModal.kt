package com.maisha.game.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.maisha.game.R
import com.maisha.game.data.CountryCatalog
import com.maisha.game.data.model.Character
import com.maisha.game.data.model.PerformanceRating
import com.maisha.game.data.model.PerformanceReview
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
import com.maisha.game.ui.kit.StatusPill
import com.maisha.game.ui.theme.HeroScenePalettes
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.util.formatMoney

/**
 * Prompt 48 Full-Screen Review Day Scene styled via [StorySceneComposedCanvas]
 * showcasing calibration results, narrative explanations, raise/bonus outcomes, and appeals.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReviewDaySceneModal(
    character: Character,
    review: PerformanceReview,
    onAppeal: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = MaishaKitTheme.tokens
    val ratingTone = when (review.rating) {
        PerformanceRating.EXCEEDS -> Tone.POSITIVE
        PerformanceRating.MEETS -> Tone.INFO
        PerformanceRating.NEEDS_IMPROVEMENT -> Tone.WARNING
        PerformanceRating.UNACCEPTABLE -> Tone.DANGER
    }
    val mood = when (review.rating) {
        PerformanceRating.EXCEEDS -> SceneMood.WARM_JOY
        PerformanceRating.MEETS -> SceneMood.CRISP_FOCUS
        PerformanceRating.NEEDS_IMPROVEMENT -> SceneMood.SEPIA_MEMORY
        PerformanceRating.UNACCEPTABLE -> SceneMood.TENSE_NOIR
    }
    val sceneSpec = remember(character.countryCode, review.year, mood) {
        val flavor = CountryCatalog.flavorFor(character.countryCode)
        val season = HeroScenePalettes.seasonFor(character.countryCode, character.age)
        SceneSpec(
            setting = StorySceneSetting.MEETING_ROOM,
            timeOfDay = SceneTimeOfDay.AFTERNOON,
            season = season,
            weather = HeroScenePalettes.weatherFor(character.countryCode, season, character.age, isHospitalOrInterior = true),
            props = listOf(SceneProp.LAPTOP, SceneProp.COFFEE_MUG),
            npcSlots = listOf(NpcSlotPlacement(side = 1, scale = 1.0f, variant = 2)),
            mood = mood,
            countryCode = character.countryCode,
            category = StoryEventCategory.CAREER,
            moneyAppLabel = flavor.popularMoneyAppOrBank ?: "Bank",
            countryMotif = resolveCountryMotif(character.countryCode),
            variantSeed = review.year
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
                        .height(190.dp)
                ) {
                    StorySceneComposedCanvas(
                        spec = sceneSpec,
                        modifier = Modifier.fillMaxSize(),
                        resultZoom = true
                    )
                    StatusPill(
                        label = ratingString(review.rating),
                        tone = ratingTone,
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
                        text = stringResource(R.string.review_day_title_fmt, review.year),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = stringResource(R.string.review_day_score_fmt, review.score),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.resolve(ratingTone).accent
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            label = stringResource(R.string.review_day_raise_fmt, review.raisePct),
                            tone = if (review.raisePct > 0) Tone.POSITIVE else Tone.NEUTRAL
                        )
                        if (review.bonusCash > 0) {
                            StatusPill(
                                label = stringResource(
                                    R.string.review_day_bonus_fmt,
                                    formatMoney(review.bonusCash, character.countryCode)
                                ),
                                tone = Tone.POSITIVE
                            )
                        }
                    }

                    if (review.wasUnfairlyCalibrated && !review.appealAttempted) {
                        InlineBanner(
                            message = stringResource(R.string.review_day_calibration_alert),
                            severity = BannerSeverity.WARNING
                        )
                    }

                    LedgeCard(
                        variant = LedgeCardVariant.TINTED,
                        tone = Tone.NEUTRAL,
                        hasLedge = false,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            review.narrativeLines.forEach { line ->
                                Text(
                                    text = "• $line",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.inkPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    val canAppeal = !review.appealAttempted && (
                        review.wasUnfairlyCalibrated ||
                            review.rating == PerformanceRating.NEEDS_IMPROVEMENT ||
                            review.rating == PerformanceRating.UNACCEPTABLE
                        )
                    if (canAppeal) {
                        LedgeButton(
                            text = stringResource(R.string.review_day_appeal_btn),
                            onClick = onAppeal,
                            variant = LedgeButtonVariant.SECONDARY,
                            tone = Tone.WARM,
                            size = LedgeButtonSize.MEDIUM,
                            fillMaxWidth = true
                        )
                    }

                    LedgeButton(
                        text = stringResource(R.string.review_day_continue_btn),
                        onClick = onDismiss,
                        variant = LedgeButtonVariant.PRIMARY,
                        tone = ratingTone,
                        size = LedgeButtonSize.MEDIUM,
                        fillMaxWidth = true
                    )
                }
            }
        }
    }
}

@Composable
fun ratingString(rating: PerformanceRating): String = when (rating) {
    PerformanceRating.EXCEEDS -> stringResource(R.string.review_rating_exceeds)
    PerformanceRating.MEETS -> stringResource(R.string.review_rating_meets)
    PerformanceRating.NEEDS_IMPROVEMENT -> stringResource(R.string.review_rating_needs)
    PerformanceRating.UNACCEPTABLE -> stringResource(R.string.review_rating_unacceptable)
}
