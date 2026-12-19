# Maisha Font Assets & Licences (`docs/FONT_LICENSES.md`)

All typography in Maisha uses verified open-licence and standard system font families suitable for commercial Play Store distribution without extra bundled font bloat.

| Font / Resource | Scope | Location / Source | Licence | Size (Bytes) | Notes |
|---|---|---|---|---:|---|
| **Fredoka** | UI headlines, labels, tabular numerals (`TabularFigures`) | `app/src/main/res/font/fredoka.ttf` (Google Fonts) | **SIL Open Font License 1.1 (OFL-1.1)** | `159,184 B` | Active for Latin-script UI via `MaishaFontFamily`; automatically falls back to system `SansSerif` on non-Latin scripts (`NON_LATIN_SCRIPT_LANGUAGES`). |
| **Platform Serif (`FontFamily.Serif`)** | Engraved Tombstone epitaphs & documentary/memorial chapter titles | Android Framework System Serif | **Apache 2.0 / System Standard** | `0 B` | Selected over bundling an extra TTF so APK binary footprint remains compact (`< 80 KB` subset cap respected cleanly at zero additional bytes). |
