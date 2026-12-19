# Content Disclosure, Rating & Safety Controls — Maisha (`com.maisha.game`)

## 1. Target Age Rating (IARC / Google Play / PEGI / ESRB)

Maisha is designed for a **12+ / Teen** audience (`PEGI 12`, `ESRB Teen`, `USK 12`):
- **Simulated Themes:** Non-graphic life decisions covering careers, finance, relationships, minor crime trials/incarceration, aging, mortality, and mild alcohol/substance life-event references.
- **No Real-Money Gambling:** Investment/stock/business outcomes are single-player fictional currency mechanics using country-scaled in-game funds; there is no cash-out, casino wagering, or loot-box monetization.
- **No Open Multiplayer Chat / UGC Sharing:** All stories and NPCs live locally; share cards and optional diagnostic exports use the system share sheet initiated strictly by the player.

## 2. Player Content Comfort & Safety Safeguards

Inside **Settings &rarr; Content Comfort**, players can toggle four fine-grained story filters (`ContentComfortSettings` in `ContentSafety.kt`):
1. **Violence & Crime** (`violence_crime`)
2. **Mature Romance** (`mature_romance`)
3. **Substance Use** (`substance_use`)
4. **Death & Self-Harm References** (`death_self_harm`)

Additional built-in safeguards (`ContentSafetyCatalog.kt`):
- Sensitive or crisis-adjacent story events display a one-tap **Need support? Visit findahelpline.com** attribution card opening [https://findahelpline.com](https://findahelpline.com) cleanly with zero tracking parameters.
- Content filters apply uniformly across random year events AND delayed scheduled consequence events (`EventRepository.resolveScheduledEvent`).

## 3. Fictionality & Third-Party Trademarks

- Character names, employers, courtrooms, headlines (`WorldCatalog`), and local financial/transit terms (`CountryCatalog`) represent fictionalized life-simulation archetypes scaled via PPP (`EconomyScaler`).
- The in-world **Simu** phone hub displays localized payment/wallet terminology (such as country financial instruments and mobile money flavor labels) strictly inside Maisha's generic token palette without third-party brand logos or trademark color schemes.

## 4. Procedural & AI-Assisted Content Disclosure

- Event JSON corpora (`1,432` base events across `37` curated packs in `app/src/main/assets/data/events/`) and UI resource translations are authored and curated using structured domain schemas, deterministic lint/coverage gates (`lintEvents`, `GlobalContentCoverageTest`), and translation pipeline tooling (`scripts/backfill_translations.py`).
- Automated localization checks enforce byte-for-byte `{placeholder}` and `printf` token parity (`EventLocalizationTokenParityTest`) and isolate flagged items into a human-review queue (`docs/translation_review_queue.json`) prior to release shipping.
