# Maisha Audio & Haptic Feedback Map (`docs/FEEDBACK_MAP.md`)

> Updated for **Prompt 24 (AudioDirector, Stage Ambient Beds, Mood Layer & 29 SFX)**. See [`docs/AUDIO_LICENSES.md`](AUDIO_LICENSES.md) for full asset origins and CC0 1.0 synthesis details.

## 1. Adaptive Stage Ambience & Mood Mix (`AudioDirector`)
- **Stage Beds (`1.5 s` crossfades, paused in background / during phone calls / silent ringer mode):**
  - `AudioStage.INFANCY` (`amb_infancy.ogg`)
  - `AudioStage.SCHOOL` (`amb_school.ogg`)
  - `AudioStage.CITY` (`amb_city.ogg`)
  - `AudioStage.OFFICE` (`amb_office.ogg`)
  - `AudioStage.PRISON` (`amb_prison.ogg`)
  - `AudioStage.HOSPITAL` (`amb_hospital.ogg`)
  - `AudioStage.ELDER` (`amb_elder.ogg`)
- **Calm Mood Layer (`amb_mood_calm.ogg`):** Smoothly fades in from `happiness >= 40` up to `0.65` relative gain at `happiness >= 70`.
- **Ducking:** Background ambience + calm mood layer smoothly duck to `35%` (`DUCK_MULTIPLIER = 0.35f`) whenever an Event Dialog / Celebration / Achievement / Trial modal is visible or an SFX cue triggers.

## 2. Settings Controls
- **Music & Ambience toggle + Music volume slider** (`0%..100%`, default `70%`)
- **Sound Effects toggle + Effects volume slider** (`0%..100%`, default `100%`)
- **Haptics toggle + Haptic intensity slider** (`0%..100%`, default `100%`)

## 3. Event -> Sound / Haptic Mapping (`FeedbackTypes.kt` & `FeedbackManager.kt`)

| Feedback Event / Domain Trigger | Sound Effect (`R.raw.*`) | Haptic Type | Motion / Notes |
|---|---|---|---|
| `PRIMARY_AGE_UP` | `age_up.ogg` | `SUCCESS` | Age step progression chime |
| `PRIMARY_ACTION_COMMIT` | `event_positive.ogg` | `CONFIRM` | Major gameplay action confirm |
| `SECONDARY_TAP` / `TAB_SWITCH` / `SHEET_OPEN` / `STAT_MILESTONE` | `null` (silent) | `LIGHT_TAP` / `CONFIRM` | Prevents audio fatigue on chrome |
| `MODAL_SHEET_OPEN` | `sheet_open.ogg` | `LIGHT_TAP` | Dedicated hub/modal transition cue |
| `TAP_SOFT` / `TAP_WARM` / `TAP_CRISP` | `tap_soft.ogg` / `tap_warm.ogg` / `tap_crisp.ogg` | `LIGHT_TAP` / `CONFIRM` | Tactile UI button variants |
| `CHOICE_SELECT` / `CARD_FLIP` | `button_tap.ogg` / `card_flip.ogg` | `CONFIRM` / `LIGHT_TAP` | Event card & dossier flip |
| `DICE_ROLL` | `dice_roll.ogg` | `CONFIRM` | Weighted Schema 2.0 outcome anticipation |
| `EVENT_POSITIVE_OUTCOME` / `EVENT_NEGATIVE_OUTCOME` | `event_positive.ogg` / `event_negative.ogg` | `SUCCESS` / `WARNING` | Narrative outcome stings |
| `MONEY_GAIN` / `COIN_CLINK` / `CASH_TILL` / `PURCHASE` | `money_gain.ogg` / `coin.ogg` / `till.ogg` / `purchase.ogg` | `SUCCESS` / `CONFIRM` | Finance, hustles, commerce |
| `CAREER_PROMOTION` / `SKILL_LEVEL_UP` | `event_positive.ogg` / `level_up.ogg` | `CONFIRM` / `SUCCESS` | Skill gain & promotion shimmer |
| `SCHOOL_BELL` / `GRADUATION_CHEER` | `school_bell.ogg` / `graduation_cheer.ogg` | `CONFIRM` / `SUCCESS` | Academics & degree milestones |
| `BABY_MILESTONE` / `WEDDING_BELL` | `baby_laugh.ogg` / `wedding_bell.ogg` | `SUCCESS` | Family celebrations |
| `COURT_GAVEL` / `CELL_DOOR` / `ARREST_OR_CRISIS` | `gavel.ogg` / `cell_door.ogg` / `event_negative.ogg` | `WARNING` / `ERROR` | Justice, sentencing, crisis alerts |
| `HOSPITAL_BEEP` / `HEARTBEAT_SLOW` | `hospital_beep.ogg` / `heartbeat_slow.ogg` | `SUCCESS` / `WARNING` | Clinic care & critical health pulse |
| `PHONE_BUZZ` / `NOTIFICATION_PING` / `DOOR_KNOCK` | `phone_buzz.ogg` / `notification_ping.ogg` / `door_knock.ogg` | `LIGHT_TAP` / `CONFIRM` | Simu hub, headlines, visitor knocks |
| `ERROR_ALERT` / `CHARACTER_DEATH` | `error_buzz.ogg` / `death.ogg` | `ERROR` / `WARNING` | Invalid input & end-of-life chord |
| `LIFE_MILESTONE` / `ACHIEVEMENT_UNLOCK` | `achievement_unlock.ogg` | `SUCCESS` | Milestones & Play Games trophies |
