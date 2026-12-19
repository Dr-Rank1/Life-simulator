# Maisha Audio Asset Licenses & Inventory (`docs/AUDIO_LICENSES.md`)

All audio assets in `app/src/main/res/raw/` are 100% original procedural DSP syntheses committed under [`tools/audio/generate_audio.py`](../tools/audio/generate_audio.py) (zero third-party recordings or restricted samples).

## Licence
- **Creator / Source:** Procedural DSP synthesis authored cleanly in Python (`numpy` + `soundfile` / `libvorbis`) inside `tools/audio/generate_audio.py`.
- **Licence:** **CC0 1.0 Universal (Public Domain Dedication)** — free for commercial distribution in Google Play without attribution disputes or sample clearance risk.
- **Total Prompt 24 Added Size:** `369,187 bytes` (`360.5 KB` across `8` ambient loops + `21` SFX), well under the `4,194,304 byte` (`4 MB`) ceiling.

## Ambient Stage Beds & Mood Layer (`16 kHz Mono OGG Vorbis`, `8.0 s` Seamless Loops)

| File (`app/src/main/res/raw/`) | Role / Stage | Synthesis Summary | Size (B) | Source & Licence |
|---|---|---|---:|---|
| `amb_infancy.ogg` | Infancy & Childhood stage bed | Warm cradle triad harmonics + music-box chimes + soft air bed | 36,923 | `tools/audio/generate_audio.py` (CC0 1.0) |
| `amb_school.ogg` | School & Campus stage bed | Airy courtyard breeze + gentle marimba study ostinato | 36,994 | `tools/audio/generate_audio.py` (CC0 1.0) |
| `amb_city.ogg` | City life stage bed | Distant urban fifth drone + subtle modulated street breeze | 33,275 | `tools/audio/generate_audio.py` (CC0 1.0) |
| `amb_office.ogg` | Office / Career stage bed | Soft room tone + subtle acoustic pluck pulse | 36,831 | `tools/audio/generate_audio.py` (CC0 1.0) |
| `amb_prison.ogg` | Incarceration stage bed | Low concrete hall harmonic resonance + slow wind contour | 32,712 | `tools/audio/generate_audio.py` (CC0 1.0) |
| `amb_hospital.ogg` | Low-health / Clinic stage bed | Calm room air + soft reassuring 60 BPM monitor pulse | 35,343 | `tools/audio/generate_audio.py` (CC0 1.0) |
| `amb_elder.ogg` | Elderhood stage bed | Warm major-7th porch twilight pad + gentle evening breeze | 34,904 | `tools/audio/generate_audio.py` (CC0 1.0) |
| `amb_mood_calm.ogg` | Adaptive happiness mood layer (`>= 40` happiness) | Shimmering acoustic harmonic swell blending atop active stage | 32,173 | `tools/audio/generate_audio.py` (CC0 1.0) |

## Sound Effects (`22.05 kHz Mono OGG Vorbis`)

| File (`app/src/main/res/raw/`) | Trigger / Game Cue | Source & Licence |
|---|---|---|
| `age_up.ogg`, `achievement_unlock.ogg`, `button_tap.ogg`, `death.ogg`, `event_negative.ogg`, `event_positive.ogg`, `money_gain.ogg`, `purchase.ogg` | Existing baseline SFX cues preserved (`FEEDBACK_MAP.md`) | Maisha project internal CC0 1.0 |
| `tap_soft.ogg` | Gentle UI button tap variant (`TAP_SOFT`) | `tools/audio/generate_audio.py` (CC0 1.0) |
| `tap_warm.ogg` | Warm interactive action tap (`TAP_WARM`) | `tools/audio/generate_audio.py` (CC0 1.0) |
| `tap_crisp.ogg` | Crisp confirmation tap (`TAP_CRISP`) | `tools/audio/generate_audio.py` (CC0 1.0) |
| `sheet_open.ogg` | Modal hub / detail sheet transition (`MODAL_SHEET_OPEN`) | `tools/audio/generate_audio.py` (CC0 1.0) |
| `coin.ogg` | Small coin / micro-earning clink (`COIN_CLINK`) | `tools/audio/generate_audio.py` (CC0 1.0) |
| `till.ogg` | Business / shop register payout (`CASH_TILL`) | `tools/audio/generate_audio.py` (CC0 1.0) |
| `school_bell.ogg` | School milestone & exam alert (`SCHOOL_BELL`) | `tools/audio/generate_audio.py` (CC0 1.0) |
| `phone_buzz.ogg` | Simu phone hub & notification vibrate chime (`PHONE_BUZZ`) | `tools/audio/generate_audio.py` (CC0 1.0) |
| `door_knock.ogg` | Home / landlord / social visit cue (`DOOR_KNOCK`) | `tools/audio/generate_audio.py` (CC0 1.0) |
| `hospital_beep.ogg` | Clinic visit / recovery monitor cue (`HOSPITAL_BEEP`) | `tools/audio/generate_audio.py` (CC0 1.0) |
| `gavel.ogg` | Courtroom verdict & civic ruling (`COURT_GAVEL`) | `tools/audio/generate_audio.py` (CC0 1.0) |
| `cell_door.ogg` | Prison sentencing iron bolt (`CELL_DOOR`) | `tools/audio/generate_audio.py` (CC0 1.0) |
| `baby_laugh.ogg` | Child birth celebration (`BABY_MILESTONE`) | `tools/audio/generate_audio.py` (CC0 1.0) |
| `wedding_bell.ogg` | Marriage celebration (`WEDDING_BELL`) | `tools/audio/generate_audio.py` (CC0 1.0) |
| `graduation_cheer.ogg` | School / University graduation (`GRADUATION_CHEER`) | `tools/audio/generate_audio.py` (CC0 1.0) |
| `level_up.ogg` | Skill level gain, job promotion, fame tier (`SKILL_LEVEL_UP`) | `tools/audio/generate_audio.py` (CC0 1.0) |
| `error_buzz.ogg` | Blocked / invalid action alert (`ERROR_ALERT`) | `tools/audio/generate_audio.py` (CC0 1.0) |
| `card_flip.ogg` | Choice / dossier card flip (`CARD_FLIP`) | `tools/audio/generate_audio.py` (CC0 1.0) |
| `dice_roll.ogg` | Schema 2.0 weighted outcome roll (`DICE_ROLL`) | `tools/audio/generate_audio.py` (CC0 1.0) |
| `notification_ping.ogg` | Headline / breaking alert chime (`NOTIFICATION_PING`) | `tools/audio/generate_audio.py` (CC0 1.0) |
| `heartbeat_slow.ogg` | High-stakes health / crisis pulse (`HEARTBEAT_SLOW`) | `tools/audio/generate_audio.py` (CC0 1.0) |
