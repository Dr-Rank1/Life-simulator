# Maisha Audio, Haptic & Motion Feedback Map (`docs/FEEDBACK_MAP.md`)

Single source of truth implemented in [`FeedbackManager.kt`](../app/src/main/java/com/maisha/game/feedback/FeedbackManager.kt) (`GameFeedbackEvent` + `feedbackCueFor`), [`MaishaMotion.kt`](../app/src/main/java/com/maisha/game/ui/theme/MaishaMotion.kt), and [`CelebrationOverlay.kt`](../app/src/main/java/com/maisha/game/ui/celebration/CelebrationOverlay.kt).

## Design Principles
1. **Primary actions earn audio; secondary taps stay silent** — avoids sound fatigue across frequent scrolling, tab switches, sheet opens, and chip toggles while keeping tactile haptics enabled.
2. **Predefined `VibrationEffect` on Android 10+ (API 29+)** — uses `VibrationEffect.EFFECT_TICK`, `EFFECT_CLICK`, `EFFECT_DOUBLE_CLICK`, and `EFFECT_HEAVY_CLICK` on hardware actuators when available, falling back to tuned `createOneShot` / `createWaveform` patterns (or `View.performHapticFeedback`) on API 26–28.
3. **Proportional celebration scaling** — stat/progression milestones (`PROMOTION`, `YEAR_QUEST`, `BUCKET_LIST`, `FAME_TIER`, `STAT_MILESTONE`) trigger a compact floating **Sparkle Pill** without blocking gameplay; full **Confetti Overlay** is reserved strictly for life milestones (`AGE_MILESTONE_*`, `LIFE_MILESTONE`, `MARRIAGE`, `CHILD_BORN`, `GRADUATION`) and unlocked **Achievements**.
4. **Reduced motion compliance** — `Settings > Reduce motion` or system `ANIMATOR_DURATION_SCALE == 0` forces `snap()` transitions, instant count-ups, and static celebration/feedback badges while preserving opt-in audio and haptics.

---

## Event Feedback Matrix

| Event Type (`GameFeedbackEvent`) | Audio (`SoundEffect`) | Haptic (`HapticType` · API 29+ Predefined -> Pre-29 Fallback) | Visual Motion (`MaishaMotion`) | Trigger Scope |
|---|---|---|---|---|
| `PRIMARY_AGE_UP` | `SoundEffect.AGE_UP` | `SUCCESS` · `EFFECT_DOUBLE_CLICK` -> `[0,18,40,22]` waveform | 900 ms skippable choreography: button spring squash (`0–120 ms`), age flip (`120–300 ms`), orb stat delta cascade (`65 ms` stagger), recap slide-in | Primary (`CenterAgeUpTrigger` press) |
| `PRIMARY_ACTION_COMMIT` | `SoundEffect.EVENT_POSITIVE` | `CONFIRM` · `EFFECT_CLICK` -> `CONFIRM` / `createOneShot(18, 90)` | Container-transform sheet dismissal + rolling stat counters | Primary (apply job, surgery, loan, lifestyle purchase, relocate commit) |
| `SECONDARY_TAP` | *Silent (`null`)* | `LIGHT_TAP` · `EFFECT_TICK` -> `KEYBOARD_TAP` / `createOneShot(12, 40)` | Micro press squash (`0.97f`, `120 ms` tween / spring) | Secondary (UI cards, filter chips, list rows, info dialogs, skips) |
| `TAB_SWITCH` | *Silent (`null`)* | `LIGHT_TAP` · `EFFECT_TICK` -> `KEYBOARD_TAP` / `createOneShot(12, 40)` | Directional horizontal shared-axis transition (`DURATION_STANDARD_MS = 240 ms`) | Secondary (Bottom dock & Left nav rail tab switch) |
| `SHEET_OPEN` | *Silent (`null`)* | `LIGHT_TAP` · `EFFECT_TICK` -> `KEYBOARD_TAP` / `createOneShot(12, 40)` | Container-transform scale/alpha emergence (`DURATION_EMPHASIS_MS = 320 ms`) | Secondary (`SheetScaffold` / dossier / detail sheets) |
| `CHOICE_SELECT` | `SoundEffect.BUTTON_TAP` | `CONFIRM` · `EFFECT_CLICK` -> `KEYBOARD_TAP` / `createOneShot(16, 70)` | `StoryScene` choice press -> morph into Result card (`DURATION_EMPHASIS_MS`) | Primary (Narrative crossroads & dilemma choices) |
| `EVENT_POSITIVE_OUTCOME` | `SoundEffect.EVENT_POSITIVE` | `SUCCESS` · `EFFECT_DOUBLE_CLICK` -> `[0,18,40,22]` waveform | Positive floating `StatDeltaPill`s cascade upward + rolling `StatOrb` arcs | Primary |
| `EVENT_NEGATIVE_OUTCOME` | `SoundEffect.EVENT_NEGATIVE` | `WARNING` · `EFFECT_HEAVY_CLICK` -> `[0,30,35,45]` waveform | Danger floating `StatDeltaPill`s + transient scrim/edge alert pulse | Primary |
| `MONEY_GAIN` | `SoundEffect.MONEY_GAIN` | `SUCCESS` · `EFFECT_DOUBLE_CLICK` -> `[0,18,40,22]` waveform | Tabular `RollingMoneyText` roll (`240 ms`) + emerald delta pill | Primary (inheritance, windfalls, raises, exits, payouts) |
| `PURCHASE` | `SoundEffect.PURCHASE` | `CONFIRM` · `EFFECT_CLICK` -> `createOneShot(18, 90)` | Cash deduction roll + asset diorama/inventory update | Primary (real estate, vehicles, upgrades, stores) |
| `STAT_MILESTONE` | *Silent (`null`)* | `CONFIRM` · `EFFECT_CLICK` -> `createOneShot(18, 90)` | Compact floating gold **Sparkle Pill** (`CelebrationScale.SMALL_SPARKLE`, non-blocking, `1.2 s`) | Progression milestone (promotions, year quests, fame tier, high stat threshold) |
| `CAREER_PROMOTION` | `SoundEffect.EVENT_POSITIVE` | `CONFIRM` · `EFFECT_CLICK` -> `createOneShot(18, 90)` | Sparkle Pill (`CelebrationScale.SMALL_SPARKLE`) + career rank step advancement | Corporate / rank promotion earned |
| `LIFE_MILESTONE` | `SoundEffect.ACHIEVEMENT_UNLOCK` | `SUCCESS` · `EFFECT_DOUBLE_CLICK` -> `[0,18,40,22]` waveform | Full-screen **Confetti Overlay** (`CelebrationScale.FULL_CONFETTI`, 18 particles / 10 on `LOW` tier, `1.8 s`, tap-dismiss) | Major milestone (Marriage, Child Born, Graduation, Age 18/50/75/100) |
| `ACHIEVEMENT_UNLOCK` | `SoundEffect.ACHIEVEMENT_UNLOCK` | `SUCCESS` · `EFFECT_DOUBLE_CLICK` -> `[0,18,40,22]` waveform | Full confetti + lifecycle-gated sparkle trophy dialog (`AchievementUnlockedDialog`) | Global achievement unlock |
| `ARREST_OR_CRISIS` | `SoundEffect.EVENT_NEGATIVE` | `ERROR` · `[0,45,30,55]` high waveform (`160/220`) on all APIs | Crimson `EdgeGlowOverlay` pulse (static scrim on `LOW` / backgrounded) + Prison gate | High-stakes adverse alert |
| `CHARACTER_DEATH` | `SoundEffect.DEATH` | `WARNING` · `EFFECT_HEAVY_CLICK` -> `[0,30,35,45]` waveform | Route fade-through -> Beat 1 Tombstone fade-in (`LifeSummaryScreen`) | Terminal chapter transition |

---

## Idle Animation & Performance Tier Rules
- Every infinite `rememberInfiniteTransition` is gated by `rememberShouldRunIdleAnimation(layerKey, isScreenVisible)`:
  1. Halts automatically when the host lifecycle drops below `Lifecycle.State.STARTED` (app backgrounded / `onStop`).
  2. Halts completely when `LocalReducedMotion.current == true`.
  3. On `PerformanceTier.LOW`, the `IdleAnimationRegistry` caps concurrently ticking idle layers at **`2`** (`EdgeGlowOverlay`, `AchievementSparkleBurst`, `AppLoadingIndicator`).
