# Maisha Screenshot Harness & UI Audit (`docs/UI_AUDIT.md`)

> **Harness Engine:** Robolectric `4.14.1` with `@GraphicsMode(GraphicsMode.Mode.NATIVE)` + Compose UI `ui-test-junit4` (`sdk = [33]`), zero impact on the release APK (`testImplementation` / `test/` only).
> **Output Root:** Gitignored `app/build/screenshots/` subdirectories.

---

## 1. Regenerating All Screenshots

Run all UI screenshot suites (Light & Dark themes, `360dp` / `411dp` / `600dp`, `fontScale = 1.0 / 1.3 / 2.0`, RTL Arabic, `+40%` pseudo-locale, deuteranopia simulation, and Low performance tier) with one command:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "com.maisha.game.ui.*"
```

Pixel comparison is opt-in and behavioral assertions run inline inside each suite so host font-rendering variations never break normal CI runs.

---

## 2. Screenshot Test Suite Inventory

| Suite | Coverage | Output Folder (`app/build/screenshots/...`) |
|---|---|---|
| `UiKitScreenshotAndBehaviorTest` | All `ui/kit/` components (`LedgeCard`, `LedgeButton`, `StatOrb`, `Chips`, `SheetScaffold`, `KitGalleryScreen`) at `360dp` / `fontScale = 1.3` Light & Dark | `kit/` |
| `LifeRedesignUiAndScreenshotTest` | `LifeScreen` across fixtures, `360dp`/`411dp`/`600dp`/`640dp`, collapsible hero, tab badges, jump-to-age | `life_redesign/after/` |
| `StorySceneUiAndScreenshotTest` | All 8 `StoryEventCategory` scenes at `360dp` / `fontScale = 1.3` Light & Dark with long text + 4 choices, Result morph, locked requirement pills | `story_scene/` |
| `ActionsRedesignUiAndScreenshotTest` | `ActionsScreen` zones + 9 migrated `SheetScaffold` boards, `Suggested for you`, Prison primary zone | `actions_redesign/` |
| `FamilyRedesignUiAndScreenshotTest` | `FamilyScreen` (12-person roster, empty, incarcerated), Canvas `FamilyTreeCanvas`, `PersonDetailSheet`, `DatingMatchSheet` | `family_redesign/` |
| `CareerRedesignUiAndScreenshotTest` | `CareerScreen` across 6 stage fixtures (toddler, student, university, employed, retired, incarcerated) + `WorkplaceRosterSheet` | `career_redesign/` |
| `AssetsRedesignUiAndScreenshotTest` | `AssetsScreen` across minor, renter, homeowner, yacht/jet owner, bankrupt + 1/10/90-year Net Worth charts & My Place diorama | `assets_redesign/` |
| `FirstThreeMinutesUiAndScreenshotTest` | Sunrise splash, 3-step onboarding, guided tour coach marks, Birth Announcement creation, Slot Picker, 6-section Settings | `first_three_minutes/` |
| `LifeSummaryDocumentaryAndShareTest` | 7-beat documentary across 4-year, 45-year, 98-year dynasty lives + 4-template `1080x1920` share cards | `build/screenshots/` |
| `MotionAndAgeUpSequenceTest` | 4-timestamp Age Up choreography (`<= 900 ms`), reduced-motion snap, scaled celebrations | `motion_prompt15/` |
| `AccessibilityAndContentSafetyTest` | TalkBack, Switch Access, `2.0x` text scale, Arabic RTL, `+40%` pseudo-locale, Viénot deuteranopia simulation, `findahelpline.com` card | `a11y_safety/` |
| `LowTierScreenshotTest` | `PerformanceTier.LOW` solid surfaces, modal scrims, and Visual Quality settings | `build/screenshots/` |
| `TraitAndPassionUiTest` | `Born under...` traits reveal, `CharacterDossierSheet` & `PersonDetailSheet` TraitChips, Passion mastery ladder | `traits_passion/` |
| `WorldEngineUiAndScreenshotTest` | Creation Era presets, Hero Era titles, `WorldHeadlinesStrip`, `WorldHeadlineDetailSheet` | `world_engine/` |
| `LegacyUiAndScreenshotTest` | Hall of Generations (1-gen & 6-gen), evolved `FamilyCrestCanvas`, `FamilyPerksSheet` | `legacy_deepening/` |
| `MomentUiAndScreenshotTest` | All 7 Canvas `Moment`s + tutorials + accessible controls in Light & Dark | `moments/` |
| `DailyAndCollectionsUiAndScreenshotTest` | `DailyLifeSummaryCard`, `SlotPickerScreen` Daily card, 125-achievement gallery, 7-track `CollectionsScreen` | `daily_collections/` |

---

## 3. Audit Findings & Resolutions Across Overhaul

| Priority | Historical Issue | Resolution & Verification |
|---|---|---|
| **P0** | `Color.kt` backwards naming trap (`ObsidianBg` = light, `OffWhitePrimary` = dark ink) and hardcoded light hexes in legacy dialogs | Unified onto `MaishaTheme.colors` / `MaishaKitTheme.tokens` (`DESIGN_TOKENS.md`), removed legacy aliases, enforced via `ContrastAndTokenAuditTest` (`>= 4.5:1` AA across Light & Dark). |
| **P0** | `LazyColumn` inside `ModalBottomSheet` unbounded height crash & `DockedStatStrip` overlapping small screens | All action/detail sheets migrated to `SheetScaffold` (`Column + verticalScroll`), `DockedStatStrip` removed in favor of collapsing `CompactLifeHeroScene` + top-bar `MiniStatOrb`s (`LifeRedesignUiAndScreenshotTest`). |
| **P0** | Heavy `Modifier.blur(16.dp)` behind event dialogs & 1,200-line Canvas avatar redraws causing jank on entry-level devices | Replaced event blur with solid `tokens.scrim`, added `AvatarBitmapCache` LRU, and gated Haze dock via `PerformanceTier` (`PERF.md`, `LowTierScreenshotTest`). |
| **P1** | Legacy dark-era `ArrestTrialDialog`, `JobInterviewDialog`, `RoutineDilemmaDialog`, `HeirSelectionScreen` unreadable in Dark mode | Migrated all remaining legacy surface/ink references onto `MaishaKitTheme.tokens` Light/Dark tokens (`ContrastAndTokenAuditTest`). |
| **P1** | Non-Latin script fallback & `2.0x` text clipping risks | Validated `2.0x` scaling, Arabic RTL mirroring, `+40%` pseudo-locale overflow fixes, and deuteranopia non-color cues in `AccessibilityAndContentSafetyTest`. |
| **P2** | Missing visual depth on Career, Assets, People & Life Summary | Added `SchoolStagePath`, `CareerSixRankRoad`, `SalarySparkline`, `MyPlaceDioramaCard`, `FamilyTreeCanvas`, `FamilyCrestCanvas`, and 7-beat `LifeSummaryScreen`. |
