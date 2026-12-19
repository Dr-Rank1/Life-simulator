# Maisha Localization & Event Translation Coverage Report

Generated offline by `scripts/backfill_translations.py --coverage-only` (base corpus: **4737** translatable strings, **26** `<plurals>` keys, **1432** life events across `app/src/main/assets/data/events/`).

## Priority Rollout Matrix

| Priority | Locale | Name | Script / Dir | UI Strings | UI Plurals | Event Overlays |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | `sw` (`values-sw`) | Swahili (Kiswahili) | LTR | 1380/4737 (29.1%) | 26/26 (100.0%) | 15/1432 (1.0%) |
| 2 | `fr` (`values-fr`) | French (Français) | LTR | 1302/4737 (27.5%) | 26/26 (100.0%) | 0/1432 (0.0%) |
| 3 | `pt` (`values-pt`) | Portuguese (Português) | LTR | 1302/4737 (27.5%) | 26/26 (100.0%) | 0/1432 (0.0%) |
| 4 | `es` (`values-es`) | Spanish (Español) | LTR | 1302/4737 (27.5%) | 26/26 (100.0%) | 0/1432 (0.0%) |
| 5 | `hi` (`values-hi`) | Hindi (हिन्दी) | LTR | 1302/4737 (27.5%) | 26/26 (100.0%) | 0/1432 (0.0%) |
| 6 | `ar` (`values-ar`) | Arabic (العربية) | RTL (Arabic) | 83/4737 (1.8%) | 26/26 (100.0%) | 0/1432 (0.0%) |
| 7 | `de` (`values-de`) | German (Deutsch) | LTR | 83/4737 (1.8%) | 26/26 (100.0%) | 0/1432 (0.0%) |
| 8 | `id` (`values-in`) | Indonesian (Bahasa Indonesia) | LTR | 83/4737 (1.8%) | 26/26 (100.0%) | 0/1432 (0.0%) |
| 9 | `ja` (`values-ja`) | Japanese (日本語) | LTR | 83/4737 (1.8%) | 26/26 (100.0%) | 0/1432 (0.0%) |
| 10 | `fil` (`values-b+fil`) | Filipino (Tagalog) | LTR | 83/4737 (1.8%) | 26/26 (100.0%) | 0/1432 (0.0%) |

## Pipeline & QA Safeguards

- **English fallback**: Any missing UI string falls back through Android resource resolution; any missing life event, choice, or outcome falls back seamlessly to the English base pack inside `EventRepository` while retaining canonical IDs, weights, tags, and stat effects.
- **Token parity & review queue**: `{placeholders}` and `printf` specifiers (`%d`, `%1$s`, etc.) are checked automatically; flagged items (untranslated English stubs in existing locale packs, placeholder mismatches, or missing CLDR plural quantities) are written to `docs/translation_review_queue.json` with `needs_human_review: true` (`2204` items currently queued).
- **Ready for batch backfill (not executed automatically)**: Run with `GEMINI_API_KEY` and `--apply --kind all` when ready to backfill missing entries in priority order (`sw` -> `fr/pt/es/hi` -> `ar/de/id/ja/fil`).
