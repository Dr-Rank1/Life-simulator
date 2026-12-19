#!/usr/bin/env python3
"""
Backfill and audit Android UI strings, plurals, and life-event JSON overlays.

NEVER executes network calls when `--coverage-only` is passed.
Requires `--apply` (and `GEMINI_API_KEY`) to actually invoke the Gemini API and
write translated assets.

Usage:
    python scripts/backfill_translations.py --coverage-only
    python scripts/backfill_translations.py --kind all --dry-run
    GEMINI_API_KEY=... python scripts/backfill_translations.py --kind events --langs sw fr --apply
"""

from __future__ import annotations

import argparse
import json
import os
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path
from typing import Any

try:
    from google import genai
except ImportError:
    genai = None  # Optional when running --coverage-only

MODEL = "gemini-2.0-flash"

REPO_ROOT = Path(__file__).resolve().parent.parent
RES_DIR = REPO_ROOT / "app" / "src" / "main" / "res"
EVENTS_EN_DIR = REPO_ROOT / "app" / "src" / "main" / "assets" / "data" / "events"
ASSETS_DATA_DIR = REPO_ROOT / "app" / "src" / "main" / "assets" / "data"
REVIEW_QUEUE_PATH = REPO_ROOT / "docs" / "translation_review_queue.json"
COVERAGE_REPORT_PATH = REPO_ROOT / "docs" / "EVENT_TRANSLATION_COVERAGE.md"

# Priority order mandated by Maisha localization roadmap:
# Swahili first, then FR/PT/ES/HI, then AR/DE/ID/JA/FIL.
LOCALE_SPECS = [
    {"code": "sw", "name": "Swahili (Kiswahili)", "res_dir": "values-sw", "plurals": ["one", "other"], "rtl": False},
    {"code": "fr", "name": "French (Français)", "res_dir": "values-fr", "plurals": ["one", "other"], "rtl": False},
    {"code": "pt", "name": "Portuguese (Português)", "res_dir": "values-pt", "plurals": ["one", "other"], "rtl": False},
    {"code": "es", "name": "Spanish (Español)", "res_dir": "values-es", "plurals": ["one", "other"], "rtl": False},
    {"code": "hi", "name": "Hindi (हिन्दी)", "res_dir": "values-hi", "plurals": ["one", "other"], "rtl": False},
    {"code": "ar", "name": "Arabic (العربية)", "res_dir": "values-ar", "plurals": ["zero", "one", "two", "few", "many", "other"], "rtl": True},
    {"code": "de", "name": "German (Deutsch)", "res_dir": "values-de", "plurals": ["one", "other"], "rtl": False},
    {"code": "id", "name": "Indonesian (Bahasa Indonesia)", "res_dir": "values-in", "plurals": ["other"], "rtl": False},
    {"code": "ja", "name": "Japanese (日本語)", "res_dir": "values-ja", "plurals": ["other"], "rtl": False},
    {"code": "fil", "name": "Filipino (Tagalog)", "res_dir": "values-b+fil", "plurals": ["one", "other"], "rtl": False},
]

PLACEHOLDER_RE = re.compile(r"\{[A-Za-z0-9_]+\}")
PRINTF_RE = re.compile(r"%(?:\d+\$)?[-+# 0,(]*(?:\d+)?(?:\.\d+)?[a-zA-Z%]")


def extract_tokens(text: str) -> tuple[list[str], list[str]]:
    brace_tokens = sorted(PLACEHOLDER_RE.findall(text or ""))
    printf_tokens = PRINTF_RE.findall(text or "")
    return brace_tokens, printf_tokens


def has_token_parity(source: str, target: str, allow_subset_for_zero: bool = False) -> bool:
    s_brace, s_printf = extract_tokens(source)
    t_brace, t_printf = extract_tokens(target)
    if s_brace != t_brace:
        return False
    # Normalize 1-arg positional specifiers (%1$d -> %d) when comparing against 1-arg source
    def norm(tokens: list[str]) -> list[str]:
        if len(tokens) == 1:
            return [re.sub(r"^%1\$", "%", tok) for tok in tokens]
        return tokens
    sn, tn = norm(s_printf), norm(t_printf)
    if allow_subset_for_zero and set(tn).issubset(set(sn)):
        return True
    return sn == tn


def parse_string_map(path: Path) -> dict[str, tuple[str, bool]]:
    if not path.exists():
        return {}
    tree = ET.parse(path)
    out: dict[str, tuple[str, bool]] = {}
    for el in tree.getroot().findall("string"):
        name = el.attrib.get("name", "")
        translatable = el.attrib.get("translatable", "true").lower() != "false"
        text = "".join(el.itertext())
        if name:
            out[name] = (text, translatable)
    return out


def parse_plurals_map(path: Path) -> dict[str, dict[str, str]]:
    if not path.exists():
        return {}
    tree = ET.parse(path)
    out: dict[str, dict[str, str]] = {}
    for pl in tree.getroot().findall("plurals"):
        name = pl.attrib.get("name", "")
        if not name:
            continue
        out[name] = {
            item.attrib.get("quantity", "other"): "".join(item.itertext())
            for item in pl.findall("item")
        }
    return out


def collect_base_plurals() -> dict[str, dict[str, str]]:
    merged: dict[str, dict[str, str]] = {}
    merged.update(parse_plurals_map(RES_DIR / "values" / "strings.xml"))
    merged.update(parse_plurals_map(RES_DIR / "values" / "plurals.xml"))
    return merged


def collect_locale_plurals(res_folder: str) -> dict[str, dict[str, str]]:
    merged: dict[str, dict[str, str]] = {}
    merged.update(parse_plurals_map(RES_DIR / res_folder / "strings.xml"))
    merged.update(parse_plurals_map(RES_DIR / res_folder / "plurals.xml"))
    return merged


def collect_base_events() -> list[tuple[str, dict[str, Any]]]:
    items: list[tuple[str, dict[str, Any]]] = []
    for pack_path in sorted(EVENTS_EN_DIR.glob("*.json")):
        data = json.loads(pack_path.read_text(encoding="utf-8"))
        for ev in data.get("events", []):
            items.append((pack_path.name, ev))
    return items


def collect_overlay_events(lang: str) -> tuple[dict[str, dict[str, Any]], list[dict[str, Any]]]:
    overlay_dir = ASSETS_DATA_DIR / f"events_{lang}"
    overlays: dict[str, dict[str, Any]] = {}
    issues: list[dict[str, Any]] = []
    if not overlay_dir.exists():
        return overlays, issues
    for pack_path in sorted(overlay_dir.glob("*.json")):
        try:
            data = json.loads(pack_path.read_text(encoding="utf-8"))
        except Exception as exc:
            issues.append({
                "kind": "event_pack",
                "lang": lang,
                "pack": pack_path.name,
                "reason": f"invalid_json: {exc}",
                "needs_human_review": True,
            })
            continue
        for ev in data.get("events", []):
            ev_id = ev.get("id")
            if ev_id:
                overlays[ev_id] = ev
    return overlays, issues


def generate_coverage_report_and_review_queue() -> dict[str, Any]:
    base_strings = {
        k: v for k, (v, translatable) in parse_string_map(RES_DIR / "values" / "strings.xml").items()
        if translatable
    }
    base_plurals = collect_base_plurals()
    base_events = collect_base_events()
    base_events_by_id = {ev["id"]: (pack, ev) for pack, ev in base_events if ev.get("id")}

    total_strings = len(base_strings)
    total_plurals = len(base_plurals)
    total_events = len(base_events_by_id)

    review_queue: list[dict[str, Any]] = []
    summary_rows: list[dict[str, Any]] = []

    for spec in LOCALE_SPECS:
        lang = spec["code"]
        res_dir = spec["res_dir"]
        loc_strings = parse_string_map(RES_DIR / res_dir / "strings.xml")
        translated_strings = 0
        for key, en_val in base_strings.items():
            loc_entry = loc_strings.get(key)
            if not loc_entry:
                continue
            loc_val = loc_entry[0]
            if not loc_val.strip():
                continue
            # Check exact printf parity
            if not has_token_parity(en_val, loc_val):
                review_queue.append({
                    "kind": "string",
                    "lang": lang,
                    "key": key,
                    "reason": "printf_token_mismatch",
                    "needs_human_review": True,
                })
            elif loc_val.strip() == en_val.strip() and not key.startswith("settings_language_") and key != "app_name":
                review_queue.append({
                    "kind": "string",
                    "lang": lang,
                    "key": key,
                    "reason": "identical_to_english_needs_review",
                    "needs_human_review": True,
                })
            translated_strings += 1

        loc_plurals = collect_locale_plurals(res_dir)
        translated_plurals = 0
        required_qty = set(spec["plurals"])
        for key, en_forms in base_plurals.items():
            loc_forms = loc_plurals.get(key)
            if not loc_forms:
                continue
            translated_plurals += 1
            missing_qty = sorted(required_qty - set(loc_forms.keys()))
            if missing_qty:
                review_queue.append({
                    "kind": "plural",
                    "lang": lang,
                    "key": key,
                    "reason": f"missing_cldr_quantities:{','.join(missing_qty)}",
                    "needs_human_review": True,
                })
            en_sample = en_forms.get("other") or next(iter(en_forms.values()), "")
            for qty, text in loc_forms.items():
                qty_source = en_forms.get(qty, en_sample)
                if not has_token_parity(qty_source, text, allow_subset_for_zero=(qty == "zero")):
                    review_queue.append({
                        "kind": "plural",
                        "lang": lang,
                        "key": f"{key}[{qty}]",
                        "reason": "printf_token_mismatch",
                        "needs_human_review": True,
                    })

        overlays, pack_issues = collect_overlay_events(lang)
        review_queue.extend(pack_issues)
        translated_events = 0
        for ev_id, ov in overlays.items():
            base_pair = base_events_by_id.get(ev_id)
            if not base_pair:
                review_queue.append({
                    "kind": "event",
                    "lang": lang,
                    "id": ev_id,
                    "reason": "unknown_base_event_id",
                    "needs_human_review": True,
                })
                continue
            _, base_ev = base_pair
            translated_events += 1
            if ov.get("text") and not has_token_parity(base_ev.get("text", ""), ov["text"]):
                review_queue.append({
                    "kind": "event",
                    "lang": lang,
                    "id": ev_id,
                    "field": "text",
                    "reason": "placeholder_token_mismatch",
                    "needs_human_review": True,
                })
            base_choices = base_ev.get("choices", [])
            ov_choices = ov.get("choices", [])
            if ov_choices and len(ov_choices) != len(base_choices):
                review_queue.append({
                    "kind": "event",
                    "lang": lang,
                    "id": ev_id,
                    "field": "choices",
                    "reason": "choice_count_mismatch",
                    "needs_human_review": True,
                })
            for idx, b_choice in enumerate(base_choices):
                if idx >= len(ov_choices):
                    break
                o_choice = ov_choices[idx]
                for f_name in ("label", "resultText"):
                    if o_choice.get(f_name) and not has_token_parity(b_choice.get(f_name, ""), o_choice[f_name]):
                        review_queue.append({
                            "kind": "event",
                            "lang": lang,
                            "id": ev_id,
                            "field": f"choices[{idx}].{f_name}",
                            "reason": "placeholder_token_mismatch",
                            "needs_human_review": True,
                        })

        summary_rows.append({
            "code": lang,
            "name": spec["name"],
            "res_dir": res_dir,
            "rtl": spec["rtl"],
            "strings_done": translated_strings,
            "strings_total": total_strings,
            "plurals_done": translated_plurals,
            "plurals_total": total_plurals,
            "events_done": translated_events,
            "events_total": total_events,
        })

    REVIEW_QUEUE_PATH.parent.mkdir(parents=True, exist_ok=True)
    REVIEW_QUEUE_PATH.write_text(
        json.dumps(
            {
                "generated_by": "scripts/backfill_translations.py --coverage-only",
                "total_flagged": len(review_queue),
                "items": review_queue,
            },
            indent=2,
            ensure_ascii=False,
        ) + "\n",
        encoding="utf-8",
    )

    lines = [
        "# Maisha Localization & Event Translation Coverage Report",
        "",
        f"Generated offline by `scripts/backfill_translations.py --coverage-only` (base corpus: **{total_strings}** translatable strings, **{total_plurals}** `<plurals>` keys, **{total_events}** life events across `app/src/main/assets/data/events/`).",
        "",
        "## Priority Rollout Matrix",
        "",
        "| Priority | Locale | Name | Script / Dir | UI Strings | UI Plurals | Event Overlays |",
        "| --- | --- | --- | --- | --- | --- | --- |",
    ]
    for idx, row in enumerate(summary_rows, start=1):
        direction = "RTL (Arabic)" if row["rtl"] else "LTR"
        str_pct = (100.0 * row["strings_done"] / total_strings) if total_strings else 0.0
        pl_pct = (100.0 * row["plurals_done"] / total_plurals) if total_plurals else 0.0
        ev_pct = (100.0 * row["events_done"] / total_events) if total_events else 0.0
        lines.append(
            f"| {idx} | `{row['code']}` (`{row['res_dir']}`) | {row['name']} | {direction} | "
            f"{row['strings_done']}/{row['strings_total']} ({str_pct:.1f}%) | "
            f"{row['plurals_done']}/{row['plurals_total']} ({pl_pct:.1f}%) | "
            f"{row['events_done']}/{row['events_total']} ({ev_pct:.1f}%) |"
        )

    lines.extend([
        "",
        "## Pipeline & QA Safeguards",
        "",
        "- **English fallback**: Any missing UI string falls back through Android resource resolution; any missing life event, choice, or outcome falls back seamlessly to the English base pack inside `EventRepository` while retaining canonical IDs, weights, tags, and stat effects.",
        "- **Token parity & review queue**: `{placeholders}` and `printf` specifiers (`%d`, `%1$s`, etc.) are checked automatically; flagged items (untranslated English stubs in existing locale packs, placeholder mismatches, or missing CLDR plural quantities) are written to `docs/translation_review_queue.json` with `needs_human_review: true` (`" + str(len(review_queue)) + "` items currently queued).",
        "- **Ready for batch backfill (not executed automatically)**: Run with `GEMINI_API_KEY` and `--apply --kind all` when ready to backfill missing entries in priority order (`sw` -> `fr/pt/es/hi` -> `ar/de/id/ja/fil`).",
        "",
    ])
    COVERAGE_REPORT_PATH.write_text("\n".join(lines), encoding="utf-8")
    return {
        "summary": summary_rows,
        "flagged_count": len(review_queue),
    }


def translate_event_batch(client: Any, batch: list[dict[str, Any]], language_name: str) -> dict[str, Any]:
    prompt = (
        f"Translate these JSON life-simulator event texts into natural {language_name}.\n"
        "STRICT RULES:\n"
        "1. Preserve every {placeholder} token (e.g. {city}, {moneyApp}, {transportMode}) byte-for-byte.\n"
        "2. Do NOT add or remove choices or outcomes.\n"
        "3. Return valid JSON matching {\"events\": [{\"id\": ..., \"text\": ..., \"choices\": [{\"label\": ..., \"resultText\": ..., \"outcomes\": [{\"id\": ..., \"resultText\": ...}]}], \"needs_human_review\": false}]}.\n\n"
        + json.dumps({"events": batch}, ensure_ascii=False)
    )
    response = client.models.generate_content(model=MODEL, contents=prompt)
    raw = (response.text or "").strip()
    if raw.startswith("```"):
        raw = re.sub(r"^```[a-zA-Z]*\n?", "", raw)
        raw = re.sub(r"\n?```$", "", raw).strip()
    return json.loads(raw)


def translate_strings_batch(client: Any, items: dict[str, str], language_name: str) -> dict[str, str]:
    prompt = (
        f"Translate these Android app strings into natural {language_name}.\n"
        "Preserve all format specifiers (%s, %d, %1$s, %1$d, %%) verbatim. Return JSON {\"translations\": {key: translated}}.\n\n"
        + json.dumps(items, ensure_ascii=False)
    )
    response = client.models.generate_content(model=MODEL, contents=prompt)
    raw = (response.text or "").strip()
    if raw.startswith("```"):
        raw = re.sub(r"^```[a-zA-Z]*\n?", "", raw)
        raw = re.sub(r"\n?```$", "", raw).strip()
    data = json.loads(raw)
    return data.get("translations", data)


def append_strings_to_file(locale_path: Path, translations: dict[str, str]) -> None:
    if not translations:
        return
    if not locale_path.exists():
        locale_path.parent.mkdir(parents=True, exist_ok=True)
        locale_path.write_text('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n</resources>\n', encoding="utf-8")
    text = locale_path.read_text(encoding="utf-8")
    inserts = []
    for k, v in translations.items():
        escaped = (
            v.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("'", "\\'")
        )
        inserts.append(f'    <string name="{k}">{escaped}</string>')
    updated = text.replace("</resources>", "\n".join(inserts) + "\n</resources>", 1)
    locale_path.write_text(updated, encoding="utf-8")


def run_backfill(args: argparse.Namespace) -> None:
    selected_specs = [
        s for s in LOCALE_SPECS if not args.langs or s["code"] in set(args.langs)
    ]
    if not args.apply:
        print("Dry-run mode (pass --apply with GEMINI_API_KEY to call Gemini API). Generating offline report instead:")
        res = generate_coverage_report_and_review_queue()
        print(f"Coverage report written to {COVERAGE_REPORT_PATH}; review queue: {res['flagged_count']} items.")
        return

    api_key = os.environ.get("GEMINI_API_KEY")
    if not api_key:
        print("ERROR: Set the GEMINI_API_KEY environment variable when using --apply.")
        sys.exit(1)
    if genai is None:
        print("ERROR: google-genai package is required when using --apply.")
        sys.exit(1)

    client = genai.Client(api_key=api_key)
    review_items: list[dict[str, Any]] = []
    base_strings = {
        k: v for k, (v, translatable) in parse_string_map(RES_DIR / "values" / "strings.xml").items()
        if translatable
    }
    base_events = collect_base_events()

    for spec in selected_specs:
        lang = spec["code"]
        lang_name = spec["name"]
        res_dir = spec["res_dir"]
        if args.kind in ("all", "strings"):
            loc_path = RES_DIR / res_dir / "strings.xml"
            existing = parse_string_map(loc_path)
            missing = {k: v for k, v in base_strings.items() if k not in existing}
            keys = list(missing.keys())
            for i in range(0, len(keys), args.batch_size):
                chunk = {k: missing[k] for k in keys[i : i + args.batch_size]}
                translated = translate_strings_batch(client, chunk, lang_name)
                safe_batch: dict[str, str] = {}
                for k, t_val in translated.items():
                    if k in chunk and extract_tokens(chunk[k])[1] == extract_tokens(t_val)[1]:
                        safe_batch[k] = t_val
                    else:
                        review_items.append({"kind": "string", "lang": lang, "key": k, "reason": "api_token_mismatch", "needs_human_review": True})
                append_strings_to_file(loc_path, safe_batch)

        if args.kind in ("all", "events"):
            existing_overlays, _ = collect_overlay_events(lang)
            by_pack: dict[str, list[dict[str, Any]]] = {}
            for pack_name, ev in base_events:
                if ev.get("id") not in existing_overlays:
                    by_pack.setdefault(pack_name, []).append(ev)
            out_dir = ASSETS_DATA_DIR / f"events_{lang}"
            out_dir.mkdir(parents=True, exist_ok=True)
            for pack_name, missing_evs in by_pack.items():
                translated_list: list[dict[str, Any]] = []
                for i in range(0, len(missing_evs), args.batch_size):
                    chunk = missing_evs[i : i + args.batch_size]
                    res = translate_event_batch(client, chunk, lang_name)
                    for ev in res.get("events", []):
                        if ev.get("needs_human_review"):
                            review_items.append({"kind": "event", "lang": lang, "id": ev.get("id"), "reason": "model_flagged", "needs_human_review": True})
                        ev.pop("needs_human_review", None)
                        translated_list.append(ev)
                out_file = out_dir / pack_name
                out_file.write_text(json.dumps({"events": translated_list}, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    generate_coverage_report_and_review_queue()
    if review_items:
        existing_q = json.loads(REVIEW_QUEUE_PATH.read_text(encoding="utf-8"))
        existing_q["items"].extend(review_items)
        existing_q["total_flagged"] = len(existing_q["items"])
        REVIEW_QUEUE_PATH.write_text(json.dumps(existing_q, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def main() -> None:
    parser = argparse.ArgumentParser(description="Backfill and audit Maisha translations (UI + events).")
    parser.add_argument("--coverage-only", action="store_true", help="Compute offline coverage & review queue without calling API.")
    parser.add_argument("--dry-run", action="store_true", help="Alias for safe offline preview.")
    parser.add_argument("--apply", action="store_true", help="Call Gemini API and write missing translations (requires GEMINI_API_KEY).")
    parser.add_argument("--langs", nargs="*", help="Subset of language codes (default: priority order all 10).")
    parser.add_argument("--kind", choices=["all", "strings", "plurals", "events"], default="all")
    parser.add_argument("--batch-size", type=int, default=20)
    args = parser.parse_args()

    if args.coverage_only or not args.apply:
        result = generate_coverage_report_and_review_queue()
        print(f"Generated {COVERAGE_REPORT_PATH} and {REVIEW_QUEUE_PATH} ({result['flagged_count']} review items flagged).")
    else:
        run_backfill(args)


if __name__ == "__main__":
    main()
