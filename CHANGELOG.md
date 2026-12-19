# Changelog

All notable changes to **Maisha: Life Simulator** (`com.maisha.game`) are documented in this file.

## [1.1.0] - 2026-12-18 (versionCode 4)

### Added
- **Balance Simulation Harness & Audit (`Prompt 22`):** Deterministic 75,000-life (`worldEnabled=true`) and 15,000-life (`worldEnabled=false`) multi-country/archetype harness outputting `docs/BALANCE_REPORT.md` and CSV breakdowns under `docs/balance/`, plus fast-path optimization in `ContentSafetyCatalog`.
- **Global & Country Event Wave 5 (`Prompt 23`):** Expanded the corpus to `1,432` curated events across `37` JSON packs, adding 150 universal life-stage events, 8 delayed consequence events, and 20 country-specific + 20 `_world` twin events for each of all 15 supported countries (with multi-step `requires_event` arcs and authenticity notes in `docs/EVENT_COVERAGE.md`).
- **Adaptive Stage Audio & Sound Effects (`Prompt 24`):** Added lifecycle-aware `AudioDirector` with `AudioFocusRequest`, ringer respect, dialog/SFX ducking, calm-happiness adaptive mood layer, `7` seamless 8s ambient stage OGG loops, `21` synthesized OGG SFX assets under CC0 (`docs/AUDIO_LICENSES.md`), and Music / Effects / Haptics volume sliders in Settings.
- **11 Languages, Per-Script Fonts, RTL & Event Overlays (`Prompt 25`):** Added Arabic (`ar`, full RTL `LocalLayoutDirection`), German (`de`), Indonesian (`id`/`in`), Japanese (`ja`), and Filipino (`fil`) locales alongside `en`, `sw`, `fr`, `pt`, `es`, `hi`; per-script typography switching cleanly between Fredoka and system sans-serif; dedicated localized `plurals.xml` across all 11 locales; locale-aware `FormatUtils`; event localization overlay loading (`events_<lang>/`) with Swahili starter overlays; extended `scripts/backfill_translations.py` with offline coverage auditing (`docs/EVENT_TRANSLATION_COVERAGE.md`) and token-parity QA queue (`docs/translation_review_queue.json`).
- **Simu In-World Phone Hub (`Prompt 27`):** Added age-12+ Simu phone launcher button with aggregate notification badge in the top bar (strictly hidden under age 12 and during incarceration), featuring era-aware Feature Phone (`< 2008`) vs Smartphone (`>= 2008`) skins and 6 integrated apps (`Bank` with `{moneyApp}` wallet, `Feed`, `Match`, `Jobs`, `News`, `Contacts`).
- **Play Compliance, Store Assets & Release Readiness (`Prompt 26`):** Integrated Google Play In-App Review (`review-ktx` 2.0.2 with first-session, death, negative-event, and 90-day cooldown guards), Unity Ads EEA/UK consent & under-age non-behavioral metadata controls, opt-in local diagnostic feedback sharing via `FileProvider`, graceful Play Games placeholder guards, `1080x1920` Play Store screenshot generator, `docs/DATA_SAFETY.md`, `docs/CONTENT_DISCLOSURE.md`, `docs/STORE_LISTING.md`, and updated `docs/PRIVACY_POLICY.md`.

## [1.0.2] - 2026-12-10 (versionCode 3)

### Added
- Baseline Warm Sunrise UI Kit design tokens, multi-country flavor interpolation (`15` countries), World Engine eras & headlines, Career / University / Business / Crime / Double Life / Ancestry engines, Daily Life challenge mode, Unity Ads integration, Google Play Billing, and WCAG AA accessibility hardening.
