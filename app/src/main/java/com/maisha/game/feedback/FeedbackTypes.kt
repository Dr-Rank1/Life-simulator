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
    MONEY_GAIN(R.raw.money_gain),
    TAP_SOFT(R.raw.tap_soft),
    TAP_WARM(R.raw.tap_warm),
    TAP_CRISP(R.raw.tap_crisp),
    SHEET_OPEN(R.raw.sheet_open),
    COIN(R.raw.coin),
    TILL(R.raw.till),
    SCHOOL_BELL(R.raw.school_bell),
    PHONE_BUZZ(R.raw.phone_buzz),
    DOOR_KNOCK(R.raw.door_knock),
    HOSPITAL_BEEP(R.raw.hospital_beep),
    GAVEL(R.raw.gavel),
    CELL_DOOR(R.raw.cell_door),
    BABY_LAUGH(R.raw.baby_laugh),
    WEDDING_BELL(R.raw.wedding_bell),
    GRADUATION_CHEER(R.raw.graduation_cheer),
    LEVEL_UP(R.raw.level_up),
    ERROR_BUZZ(R.raw.error_buzz),
    CARD_FLIP(R.raw.card_flip),
    DICE_ROLL(R.raw.dice_roll),
    NOTIFICATION_PING(R.raw.notification_ping),
    HEARTBEAT_SLOW(R.raw.heartbeat_slow)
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
    CHARACTER_DEATH,
    TAP_SOFT,
    TAP_WARM,
    TAP_CRISP,
    MODAL_SHEET_OPEN,
    COIN_CLINK,
    CASH_TILL,
    SCHOOL_BELL,
    PHONE_BUZZ,
    DOOR_KNOCK,
    HOSPITAL_BEEP,
    COURT_GAVEL,
    CELL_DOOR,
    BABY_MILESTONE,
    WEDDING_BELL,
    GRADUATION_CHEER,
    SKILL_LEVEL_UP,
    ERROR_ALERT,
    CARD_FLIP,
    DICE_ROLL,
    NOTIFICATION_PING,
    HEARTBEAT_SLOW
}

@Immutable
data class FeedbackCue(
    val sound: SoundEffect? = null,
    val haptic: HapticType? = null
)
