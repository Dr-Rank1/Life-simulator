// app/src/main/java/com/maisha/game/feedback/FeedbackTypes.kt
package com.maisha.game.feedback

import androidx.annotation.RawRes
import androidx.compose.runtime.Immutable
import com.maisha.game.R

enum class SoundEffect(@RawRes val rawRes: Int) {
    AGE_UP(R.raw.age_up),
    ACHIEVEMENT_UNLOCK(R.raw.achievement_unlock),
    EVENT_POSITIVE(R.raw.event_positive),
    EVENT_NEGATIVE(R.raw.event_negative),
    BUTTON_TAP(R.raw.button_tap),
    DEATH(R.raw.death),
    PURCHASE(R.raw.purchase),
    MONEY_GAIN(R.raw.money_gain)
}

enum class HapticType {
    LIGHT_TAP,
    CONFIRM,
    SUCCESS,
    WARNING,
    ERROR
}

/**
 * Canonical catalog of all gameplay and chrome feedback events documented in `docs/FEEDBACK_MAP.md`.
 * Primary actions trigger audio; secondary navigation/filter/sheet taps stay silent to prevent fatigue.
 */
enum class GameFeedbackEvent {
    PRIMARY_AGE_UP,
    PRIMARY_ACTION_COMMIT,
    SECONDARY_TAP,
    TAB_SWITCH,
    SHEET_OPEN,
    CHOICE_SELECT,
    EVENT_POSITIVE_OUTCOME,
    EVENT_NEGATIVE_OUTCOME,
    MONEY_GAIN,
    PURCHASE,
    STAT_MILESTONE,
    CAREER_PROMOTION,
    LIFE_MILESTONE,
    ACHIEVEMENT_UNLOCK,
    ARREST_OR_CRISIS,
    CHARACTER_DEATH
}

@Immutable
data class FeedbackCue(
    val sound: SoundEffect? = null,
    val haptic: HapticType? = null
)
