# Maisha Design Tokens (`docs/DESIGN_TOKENS.md`)

Single source of truth for colors, surfaces, elevation, spacing, radii, typography, and motion in [`ui/theme/`](../app/src/main/java/com/maisha/game/ui/theme/).

## 1. Accessors

- **In `@Composable` UI:** Read `MaishaTheme.colors` (or `MaishaKitTheme.tokens`), backed by `LocalKitTokens` (`LightMaishaKitTokens` / `DarkMaishaKitTokens`).
- **In pure-Kotlin / unit-test non-composable helpers:** Use the non-theme semantic stat/accent constants in [`Color.kt`](../app/src/main/java/com/maisha/game/ui/theme/Color.kt) (`EmeraldCash`, `AmberWarning`, `CrimsonDanger`, `RoyalIndigo`, `TealPrimary`, `Stat*`).
- **Procedural illustration / avatar / diorama / backdrop palettes:** Live strictly in [`IllustrationPalettes.kt`](../app/src/main/java/com/maisha/game/ui/theme/IllustrationPalettes.kt). Zero `Color(0x...)` literals exist outside `ui/theme/`.

## 2. Legacy Name Migration Table

Every backwards-named alias from the pre-overhaul palette has been removed from `Color.kt` and replaced with theme-aware semantic tokens:

| Legacy Name (Removed) | Old Value Trap | New Semantic Token (`MaishaTheme.colors` / `MaishaKitTheme.tokens`) | Light Hex | Dark Hex |
|---|---|---|---|---|
| `ObsidianBg`, `CanvasBg`, `CreamBg`, `NavyDeep` | Named dark, was light | `canvas` | `#FBF8F3` | `#161412` |
| `SlateNavyCard`, `PaperWhite`, `NavySurface`, `DeepSlate` | Named dark, was white | `surface` | `#FFFFFF` | `#211D19` |
| `SlateNavyElevated`, `NavyElevated`, `DeepSlateCard` | Named dark, was light mist | `surfaceElevated` | `#F4EFE6` | `#2B2621` |
| `SlateNavyMuted`, `SurfaceMuted`, `CreamMuted`, `NavyMid`, `HairlineSoft` | Muted surface | `surfaceSunken` | `#ECE5D8` | `#110F0D` |
| `HairlineBorder`, `BorderCardSlate`, `SlateDivider`, `DividerDark`, `OutlineInk`, `Hairline` | Card border | `hairline` (`outline`) | `#DED4C4` | `#3E362E` |
| `OffWhitePrimary`, `InkPrimary`, `TextPrimary` | Named off-white, was dark ink | `inkPrimary` | `#1C1917` | `#F5F2EC` |
| `SteelSecondary`, `InkSecondary`, `TextSecondary` | Secondary ink | `inkSecondary` | `#57534E` | `#C7BFB3` |
| `SteelTertiary`, `InkTertiary`, `TextMuted` | Tertiary ink | `inkTertiary` | `#68615B` | `#9B9285` |
| `LifeGreen`, `SuccessGreen`, `BorderLipGreen`, `EmeraldCashBright` | Positive accent | `positive.accent` (`cash`) | `#047857` | `#34D399` |
| `LifeGreenPressed`, `EmeraldCashPressed` | Pressed positive | `positive.pressed` | `#065F46` | `#059669` |
| `EmeraldCashLip` | Positive 3D ledge | `positive.ledge` | `#065F46` | `#065F46` |
| `LifeGreenSoft`, `EmeraldCashSoft` | Positive tint | `positive.container` | `#ECFDF5` | `#112D24` |
| `GoldAccent` | Warning / gold | `warning.accent` | `#D97706` | `#FBBF24` |
| `GoldMuted`, `AmberWarningPressed` | Dark warning | `warning.pressed` | `#B45309` | `#D97706` |
| `AmberWarningSoft` | Warning tint | `warning.container` | `#FFFBEB` | `#352711` |
| `CoralNegative` | Danger / negative | `danger.accent` | `#DC2626` | `#EF4444` |
| `CrimsonDangerPressed` | Pressed danger | `danger.pressed` | `#B91C1C` | `#DC2626` |
| `CrimsonDangerSoft` | Danger tint | `danger.container` | `#FEF2F2` | `#3A1818` |
| `RoyalIndigoPressed`, `RoyalIndigoSoft`, `RoyalIndigoLip` | Brand variants | `brand.pressed`, `brand.container`, `brand.ledge` | `#9A3412` / `#FFF4EC` | `#EA580C` / `#361E12` |
| `TealLight` | Info accent | `info.accent` | `#0F766E` | `#2DD4BF` |
| `HeroForestStart`, `HeroForestEnd`, `HeroGoldBadge` | Hero banner | `heroBannerStart`, `heroBannerEnd`, `heroGoldBadge` | `#1E3A8A` / `#2563EB` / `#FCD34D` | `#1E293B` / `#1D4ED8` / `#FBBF24` |
| `AccentPink` | Romance / flair | `accentPink` | `#DB2777` | `#F472B6` |
| `CardMintBg` / `CardMintBorder` | Category pastel | `pastels.mint.container` / `.border` | `#ECFDF5` / `#A7F3D0` | `#112D24` / `#065F46` |
| `CardHoneyBg` / `CardHoneyBorder` | Category pastel | `pastels.honey.container` / `.border` | `#FFFBEB` / `#FDE68A` | `#352711` / `#92400E` |
| `CardAzureBg` / `CardAzureBorder` | Category pastel | `pastels.azure.container` / `.border` | `#EFF6FF` / `#BFDBFE` | `#172542` / `#1E40AF` |
| `CardRoseBg` / `CardRoseBorder` | Category pastel | `pastels.rose.container` / `.border` | `#FFF1F2` / `#FECDD3` | `#3B1822` / `#9F1239` |
| `CardLavenderBg` / `CardLavenderBorder` | Category pastel | `pastels.lavender.container` / `.border` | `#F5F3FF` / `#DDD6FE` | `#271E3E` / `#5B21B6` |
| `CardCoralBg` / `CardCoralBorder` | Category pastel | `pastels.coral.container` / `.border` | `#FEF2F2` / `#FECACA` | `#3A1818` / `#991B1B` |
| `CardTealBg` / `CardTealBorder` | Category pastel | `pastels.teal.container` / `.border` | `#F0F9FF` / `#BAE6FD` | `#122C2B` / `#115E59` |

## 3. Scale & Contrast Guarantees

- **Scale & Contrast Verification (`ContrastAndTokenAuditTest` & `MaishaContextAndSheetsTest`):** Every `inkPrimary` (`>= 7:1` on `canvas`), `inkSecondary`, and `inkTertiary` against `canvas`/`surface`/`surfaceElevated`/`surfaceSunken`, every `onContainer` on `container` across all 8 `Tone`s and 7 `Pastel`s, every `onAccent` on `accent`, and every pixel-sampled rendered text zone across all 14 Light/Dark `MaishaContext` banners passes `>= 4.5:1` WCAG AA.
- **Tactile Material System (`MaishaSurfaces.kt` & `MaishaPatterns`):** Six procedural `MaishaSurface` recipes (`PAPER`, `ENAMEL`, `GLASS`, `METAL`, `STONE`, `CLOTH`) computed with OKLab tonal ramps, 1dp inner top specular rims, layered shadows, and 12 cached 24dp `ShaderBrush` vector tile patterns (`SurfaceAssetCache`); degrades cleanly to static single-pass solid surfaces on `PerformanceTier.LOW`.
- **14 Domain Contexts (`MaishaContext.kt`):** `HEALTH`, `CAREER`, `FINANCE`, `ROMANCE`, `CRIME`, `PRISON`, `EDUCATION`, `LEISURE`, `POLITICS`, `BUSINESS`, `FAME`, `FAMILY`, `RELOCATION`, `LEGACY` mapping tailored Light/Dark banner gradients, directional contrast scrims, edge glows (`CRIME` amber neon in dark mode), surface recipes, patterns, and `LocalMaishaContext` harmonization.
- **Illustration Palettes (`IllustrationPalettes.kt`):** Houses `AvatarPalettes`, `StageBackdropPalettes`, `StorySceneColorPalettes`, `DioramaPalettes`, `ShareCardPalettes`, `MonumentPalettes`, `HeroScenePalettes`, `PeopleCareerVisualPalettes`, `MemorialAndCreationPalettes`, `JuaMascotPalettes`, and `NavChromePalettes`.
- **Typography (`Type.kt`, `docs/FONT_LICENSES.md`):** `Fredoka` (`res/font/fredoka.ttf`, SIL OFL 1.1) with `"tnum"` tabular numerals across `displayLarge`..`labelSmall` (`TabularFigures` Monospace `"tnum"`), plus system `FontFamily.Serif` (`0 B` added) for engraved tombstone epitaphs and documentary chapter headings.
- **Spacing, Radii & Elevation (`MaishaSpacing`):** `xs=4dp`, `sm=8dp`, `md=12dp`, `lg=16dp`, `xl=24dp`.
- **Radii (`MaishaRadius`):** `card=16dp`, `button=14dp`, `ageUp=22dp`, `sheet=24dp`, `avatar=20dp`.
- **Elevation & Ledge (`MaishaElevation`):** `flat=0dp`, `card=1dp`, `raised=2dp`, `overlay=8dp`, `ledgeStroke=2dp`, `ledgeOffset=3dp`.
- **Motion (`MaishaMotion`):** Shared-axis, container-transform, fade-through, predictive-back spring (`NavAnimations`), and `LocalReducedMotion`-aware specs.
