package com.maisha.game.ui.kit

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.maisha.game.R
import com.maisha.game.performance.PerformanceTier
import com.maisha.game.ui.components.JuaMascot
import com.maisha.game.ui.components.JuaPose
import com.maisha.game.ui.theme.AppIcons
import com.maisha.game.ui.theme.LocalPerformanceTier
import com.maisha.game.ui.theme.MaishaContext
import com.maisha.game.ui.theme.MaishaKitTheme
import com.maisha.game.ui.theme.Tone
import com.maisha.game.ui.theme.maishaSurface

/**
 * Twenty domain-accented Empty, Locked & Error scenes built cleanly atop [EmptyState] and [MaishaContext].
 * Note: Sad/harsh/restraint states ([INCARCERATED_LOCKED]) intentionally omit [JuaMascot].
 */
enum class DesignedStateScene(
    val domainContext: MaishaContext,
    val tone: Tone,
    val icon: ImageVector,
    val juaPose: JuaPose?,
    @StringRes val titleRes: Int,
    @StringRes val bodyRes: Int
) {
    NO_FAMILY(
        domainContext = MaishaContext.FAMILY,
        tone = Tone.WARM,
        icon = AppIcons.Family,
        juaPose = JuaPose.WAVE,
        titleRes = R.string.empty_family_title,
        bodyRes = R.string.empty_family
    ),
    NO_FRIENDS_YET(
        domainContext = MaishaContext.FAMILY,
        tone = Tone.INFO,
        icon = AppIcons.Relationship,
        juaPose = JuaPose.WAVE,
        titleRes = R.string.state_no_friends_title,
        bodyRes = R.string.state_no_friends_body
    ),
    NO_DATING_PROSPECTS(
        domainContext = MaishaContext.ROMANCE,
        tone = Tone.DANGER,
        icon = AppIcons.Relationship,
        juaPose = JuaPose.THINK,
        titleRes = R.string.dating_match_empty_title,
        bodyRes = R.string.dating_match_no_more_body
    ),
    NO_JOB_OFFERS(
        domainContext = MaishaContext.CAREER,
        tone = Tone.INFO,
        icon = AppIcons.Career,
        juaPose = JuaPose.THINK,
        titleRes = R.string.state_no_jobs_title,
        bodyRes = R.string.empty_career_no_eligible
    ),
    NO_COWORKERS(
        domainContext = MaishaContext.CAREER,
        tone = Tone.NEUTRAL,
        icon = AppIcons.Career,
        juaPose = JuaPose.IDLE,
        titleRes = R.string.state_no_coworkers_title,
        bodyRes = R.string.workplace_org_empty_team
    ),
    NO_BUSINESSES(
        domainContext = MaishaContext.BUSINESS,
        tone = Tone.WARNING,
        icon = AppIcons.Career,
        juaPose = JuaPose.POINT,
        titleRes = R.string.section_my_businesses,
        bodyRes = R.string.empty_businesses
    ),
    NO_ASSETS(
        domainContext = MaishaContext.FINANCE,
        tone = Tone.POSITIVE,
        icon = AppIcons.Wealth,
        juaPose = JuaPose.POINT,
        titleRes = R.string.nav_assets,
        bodyRes = R.string.empty_assets
    ),
    NO_INVESTMENTS(
        domainContext = MaishaContext.FINANCE,
        tone = Tone.POSITIVE,
        icon = AppIcons.Wealth,
        juaPose = JuaPose.THINK,
        titleRes = R.string.state_no_investments_title,
        bodyRes = R.string.state_no_investments_body
    ),
    NO_HEIRLOOMS(
        domainContext = MaishaContext.LEGACY,
        tone = Tone.WARM,
        icon = AppIcons.HeirCrown,
        juaPose = JuaPose.IDLE,
        titleRes = R.string.state_no_heirlooms_title,
        bodyRes = R.string.state_no_heirlooms_body
    ),
    NO_PETS(
        domainContext = MaishaContext.LEISURE,
        tone = Tone.WARM,
        icon = AppIcons.Happiness,
        juaPose = JuaPose.WAVE,
        titleRes = R.string.state_no_pets_title,
        bodyRes = R.string.state_no_pets_body
    ),
    NO_TIMELINE_EVENTS(
        domainContext = MaishaContext.LEISURE,
        tone = Tone.BRAND,
        icon = AppIcons.Sunrise,
        juaPose = JuaPose.WAVE,
        titleRes = R.string.empty_ancestry_title,
        bodyRes = R.string.empty_event_log_life
    ),
    NOTHING_UNLOCKED_ACHIEVEMENTS(
        domainContext = MaishaContext.FAME,
        tone = Tone.WARM,
        icon = AppIcons.Achievements,
        juaPose = JuaPose.POINT,
        titleRes = R.string.empty_achievements_title,
        bodyRes = R.string.empty_achievements_message
    ),
    NOTHING_UNLOCKED_COLLECTIONS(
        domainContext = MaishaContext.LEGACY,
        tone = Tone.WARM,
        icon = AppIcons.Achievements,
        juaPose = JuaPose.POINT,
        titleRes = R.string.state_no_collections_title,
        bodyRes = R.string.state_no_collections_body
    ),
    INCARCERATED_LOCKED(
        domainContext = MaishaContext.PRISON,
        tone = Tone.MUTED,
        icon = AppIcons.CourtGavel,
        juaPose = null, // No Jua during prison / harsh punishment states
        titleRes = R.string.state_incarcerated_title,
        bodyRes = R.string.state_incarcerated_body
    ),
    UNDERAGE_LOCKED(
        domainContext = MaishaContext.EDUCATION,
        tone = Tone.INFO,
        icon = AppIcons.Education,
        juaPose = JuaPose.IDLE,
        titleRes = R.string.state_underage_title,
        bodyRes = R.string.state_underage_body
    ),
    EMPTY_SAVE_SLOT(
        domainContext = MaishaContext.FAMILY,
        tone = Tone.WARM,
        icon = AppIcons.Sunrise,
        juaPose = JuaPose.WAVE,
        titleRes = R.string.state_empty_slot_title,
        bodyRes = R.string.empty_no_character
    ),
    OFFLINE_FLAVOR_NOTICE(
        domainContext = MaishaContext.RELOCATION,
        tone = Tone.INFO,
        icon = AppIcons.Sunrise,
        juaPose = JuaPose.WORRIED,
        titleRes = R.string.jua_offline_flavor_title,
        bodyRes = R.string.jua_offline_flavor_body
    ),
    SAVE_FAILED(
        domainContext = MaishaContext.CRIME,
        tone = Tone.DANGER,
        icon = AppIcons.Tombstone,
        juaPose = JuaPose.WORRIED,
        titleRes = R.string.state_save_failed_title,
        bodyRes = R.string.state_save_failed_body
    ),
    LOAD_CORRUPTED(
        domainContext = MaishaContext.PRISON,
        tone = Tone.WARNING,
        icon = AppIcons.Exam,
        juaPose = JuaPose.WORRIED,
        titleRes = R.string.state_load_corrupted_title,
        bodyRes = R.string.state_load_corrupted_body
    ),
    SYNC_UNAVAILABLE(
        domainContext = MaishaContext.RELOCATION,
        tone = Tone.INFO,
        icon = AppIcons.Sunrise,
        juaPose = JuaPose.WORRIED,
        titleRes = R.string.state_sync_unavailable_title,
        bodyRes = R.string.state_sync_unavailable_body
    )
}

/**
 * Renders any [DesignedStateScene] with its Prompt 30 domain pattern/surface accent and optional [JuaMascot].
 */
@Composable
fun DesignedEmptyState(
    scene: DesignedStateScene,
    modifier: Modifier = Modifier,
    ctaLabel: String? = null,
    onCtaClick: (() -> Unit)? = null
) {
    val tokens = MaishaKitTheme.tokens
    val lowTier = LocalPerformanceTier.current == PerformanceTier.LOW
    val ctxPalette = scene.domainContext.palette(tokens.isDark)
    val badgeShape = when (scene.domainContext.medallionShape) {
        MedallionShape.CIRCLE -> CircleShape
        MedallionShape.ROUNDED_SQUARE -> RoundedCornerShape(18.dp)
    }

    EmptyState(
        title = stringResource(scene.titleRes),
        body = stringResource(scene.bodyRes),
        icon = scene.icon,
        tone = scene.tone,
        ctaLabel = ctaLabel,
        onCtaClick = onCtaClick,
        modifier = modifier
            .fillMaxWidth()
            .maishaSurface(
                recipe = scene.domainContext.surfaceRecipe,
                tokens = tokens,
                tone = scene.tone,
                cornerRadius = 16.dp,
                lowTier = lowTier,
                pattern = scene.domainContext.pattern,
                patternAlpha = 0.06f,
                includeOuterShadow = false
            ),
        vectorIllustration = {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(badgeShape)
                    .background(ctxPalette.cardTint)
                    .border(1.5.dp, ctxPalette.accent.copy(alpha = 0.55f), badgeShape),
                contentAlignment = Alignment.Center
            ) {
                if (scene.juaPose != null) {
                    JuaMascot(pose = scene.juaPose, size = 58.dp)
                } else {
                    Icon(
                        imageVector = scene.icon,
                        contentDescription = null,
                        tint = ctxPalette.accent,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }
    )
}
