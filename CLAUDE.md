# CLAUDE.md — Maisha (Life Simulator) Master AI Guide

> **Authoritative technical, architectural, UI, and gameplay specification for Claude AI (and any AI assistant) working in `c:\Users\Ian\Documents\Apps\Life-simulator` (`com.maisha.game`).**
> **Last Synced with Codebase:** Room v34 (`exportSchema = true`, Android `compileSdk`/`targetSdk 36`, `minSdk 26`, `versionCode 4`, `versionName 1.1.0`, Kotlin `2.0.21`, Jetpack Compose BOM `2024.12.01`, Unity Ads `4.21.0`, Play Billing `8.0.0`, Play In-App Review `2.0.2`, Room `2.6.1`, 37 event packs / 1,432 authored events + `events_sw/` localized overlays, 30 canonical Traits + deterministic `GameRandom`, `WorldEngine` with 68 world events across 15 countries + 3 Era presets, Deepened Family Legacy w/ Estate + 16 Heirlooms + 5-tier Family Crest + 8 Family Perks + Hall of Generations, Daily Life UTC challenge w/ Streak + Weekly Freeze + Life Score, 125 Achievements + 7-track `CollectionsScreen` w/ Portrait Frames, `Simu` in-world phone hub (`age >= 12`), adaptive `AudioDirector` (`7` stage ambient beds + calm mood layer + `29` OGG SFX = `37` `.ogg` files), fair `AdPacingPolicy` + 3 rewarded placements + EEA/UK consent & under-age ad flags, 15 countries, `11` languages incl. Arabic `ar` RTL & dedicated `plurals.xml`).

---

## 1. What Maisha Is & Core Design Philosophy

**Maisha** (Swahili for *life*) is an **offline-first, single-player Android life simulation game** in the BitLife / Another Life / Age Sim genre. Players create a character (or pick a scenario/archetype), live **one calendar year per turn** from birth through infancy, school, university, adult careers, romance, startups, politics, crime, wealth, and mortality — and upon death, receive a commemorative tombstone monument with a silk-sash ribbon and continue the family dynasty as an adult child heir.

### Core Design Pillars
1. **Player Agency Over Passive Randomness:** Between age-ups, players actively manage 5 primary tabs (`LIFE`, `CAREER`, `ASSETS`, `FAMILY`, `ACTIONS`) with deep interactive systems: school cliques & clubs, workplace rosters & PIP rebuttals, matchmaking candidate sheets, startups & family hiring, political rallies, underworld casing & tactical prison break grids, revolving credit lines, and global emigration.
2. **True Global Flavor Across 15 Countries:** Not a US template with swapped flags. Maisha natively models **Kenya (`KE`), Nigeria (`NG`), South Africa (`ZA`), Egypt (`EG`), United States (`US`), Canada (`CA`), United Kingdom (`GB`), France (`FR`), Germany (`DE`), India (`IN`), Japan (`JP`), Philippines (`PH`), Indonesia (`ID`), Brazil (`BR`), and Mexico (`MX`)** with distinct currencies, PPP-inspired `EconomyScaler` multipliers, name catalogs (40+ male/female/surname entries each), exam titles, transport modes, mobile money/bank apps, hospitals, holidays, localized jobs, localized property names, and country-authentic financial instruments.
3. **Offline-First Resilience:** All 37 event JSON packs (`1,432` events incl. `_world` twins and `scheduled_only` consequences) plus localized overlay packs (`events_sw/starter_events.json` w/ 15 Swahili overlays), 8 content fallback JSONs, procedural 2D Canvas avatar rendering (`ProceduralAvatarPortrait` with `AvatarBitmapCache`), synthesized OGG Vorbis ambient stage loops & SFX (`res/raw/*.ogg`, `37` files total), and pure Kotlin domain engines run 100% locally with zero network dependency. Background network prefetchers (10 flavor APIs + RandomUser) only enrich optional caches and fail silently offline.
4. **Pure Kotlin Domain Layer:** Business logic lives in `app/src/main/java/com/maisha/game/domain/` and **must never import Android framework types** (`Context`, `View`, `Bitmap`, `Compose`, `Room`). Engines accept immutable `Character` copies and return updated copies + typed sealed results.

---

## 2. Tech Stack, Build Config & Verification Commands

### Build & Dependency Versions (`gradle/libs.versions.toml` & `app/build.gradle.kts`)
- **Namespace / App ID:** `com.maisha.game`
- **SDK:** `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`, `JavaVersion.VERSION_17`
- **Core:** AGP `8.7.3`, Kotlin `2.0.21`, KSP `2.0.21-1.0.28`, `coreKtx 1.15.0`, `lifecycle 2.8.7`, `activityCompose 1.9.3`, `appcompat 1.7.0`, `core-splashscreen 1.0.1`
- **UI:** Jetpack Compose BOM `2024.12.01`, Material 3 + `material-icons-core` (with compact 82-icon `ui/theme/icons/` subset), `navigation-compose 2.8.5`, `haze 1.3.1` (`haze-materials`, gated by `PerformanceTier`), `compose-shimmer 1.3.1`, `material-kolor 2.0.2`, `coil-compose 2.7.0`, `kotlinx-collections-immutable 0.3.8`, `profileinstaller 1.4.1`
- **DI & Persistence:** Dagger Hilt `2.52`, `hilt-navigation-compose 1.2.0`, Room `2.6.1` (DB version `34`, schemas exported to `app/schemas/`), DataStore Preferences `1.1.1`, `kotlinx-serialization-json 1.7.3`
- **Background & Network:** AndroidX WorkManager `2.10.0` + `hilt-work 1.2.0`, OkHttp `4.12.0`
- **Monetization & Platform:** Unity Ads SDK `4.21.0` (`USE_TEST_ADS = true` in debug, `false` in release; `UNITY_GAME_ID = "6237472"`, pre-init `gdpr.consent` / `privacy.consent` / `user.nonbehavioral` / `privacy.useroveragelimit` metadata flags), Google Play Billing `8.0.0` (`billing-ktx`), Google Play Games Services v2 `20.1.2` (`play-services-games-v2`), Google Play In-App Review `2.0.2` (`review-ktx`)
- **Testing & Diagnostics:** JUnit `4.13.2`, Robolectric `4.14.1`, `kotlinx-coroutines-test 1.9.0`, `androidx.compose.ui:ui-test-junit4`, `okhttp-mockwebserver 4.12.0`, `leakcanary-android 2.14` (`debugImplementation` only)

### Essential Commands (Run from Repo Root)
```powershell
# Build debug APK
.\gradlew.bat assembleDebug

# Install debug build on connected device/emulator
.\gradlew.bat :app:installDebug

# Lint all event JSON packs (Schema 2.0 linter + ContentSafetyAuditTest)
.\gradlew.bat lintEvents

# Run full unit + Robolectric + content coverage test suite
.\gradlew.bat testDebugUnitTest

# Run specific domain or content test suites
.\gradlew.bat :app:testDebugUnitTest --tests "com.maisha.game.data.GlobalContentCoverageTest"
.\gradlew.bat :app:testDebugUnitTest --tests "com.maisha.game.domain.GameExpansionFeaturesTest"
.\gradlew.bat :app:testDebugUnitTest --tests "com.maisha.game.ui.StageGatingUiTest"

# Audit localization & plural coverage offline (zero network calls)
python scripts/backfill_translations.py --coverage-only

# Backfill missing translations across sw, fr, pt, es, hi, ar, de, id, ja, fil (requires GEMINI_API_KEY + google-genai)
python scripts/backfill_translations.py
```

---

## 3. Complete Repository & Package Structure

```text
Life-simulator/
├── CHANGELOG.md                             # Version release history (v1.1.0 / versionCode 4)
├── CLAUDE.md                                # THIS FILE — Master AI technical & gameplay reference
├── README.md                                # Project landing page
├── docs/                                    # Docs (GAME_OVERVIEW, EVENTS_SYSTEM, EVENT_COVERAGE, BALANCE_REPORT, UI_AUDIT, AUDIO_LICENSES, DATA_SAFETY, CONTENT_DISCLOSURE, STORE_LISTING, EVENT_TRANSLATION_COVERAGE, GEMINI, PRIVACY_POLICY, ...)
├── scripts/backfill_translations.py         # Gemini API translation + coverage/token-parity audit for 10 non-English locales
├── production/                              # Play Store listing, release checklist, 1024/512 icons, screenshots
└── app/src/
    ├── main/
    │   ├── AndroidManifest.xml              # INTERNET, VIBRATE, POST_NOTIFICATIONS, AD_ID, BILLING; WorkManagerInitializer removed (on-demand HiltWorkerFactory)
    │   ├── assets/data/
    │   │   ├── content/                     # 8 bundled fallback JSON string lists (artworks, books, car_makes, insults, quotes, space_news, streets, wanted)
    │   │   └── events/                      # 37 authored LifeEvent JSON packs (1,432 total events) + events_sw/ overlays (15 starter events)
    │   ├── res/
    │   │   ├── drawable/                    # Vector avatar fallback layers, launcher vectors, notification icon
    │   │   ├── drawable-nodpi/              # WebP artwork for onboarding, achievements, assets, jobs, nav, empty states
    │   │   ├── font/fredoka.ttf             # Primary UI font family for Latin-script locales (FontFamily.SansSerif for ar/hi/ja)
    │   │   ├── raw/                         # 37 synthesized OGG Vorbis assets (7 ambient stage beds + calm layer + 29 SFX)
    │   │   └── values{,-ar,-b+fil,-de,-es,-fr,-hi,-in,-ja,-pt,-sw}/ # strings.xml + dedicated plurals.xml across 11 languages + values-night/
    │   └── java/com/maisha/game/
    │       ├── MainActivity.kt              # Splash hold until events + slots load; isSystemInDarkTheme() + MaishaSunriseSplashOverlay (< 1.2s); deferred Unity Ads init (1.5s); Play Billing refreshPurchases onResume
    │       ├── MaishaApplication.kt         # @HiltAndroidApp + Configuration.Provider; PlayGamesSdk init; WorkManager daily reminder & content prefetcher
    │       ├── ads/                         # AdManager (Unity Ads 4.21 w/ EEA/UK consent & under-age metadata), AdUnitConfig, AdFrequencyController (AdPacingPolicy), SessionAdTracker
    │       ├── billing/                     # BillingManager (@Singleton, Play Billing 8.0), BillingProducts
    │       ├── data/
    │       │   ├── *Catalog.kt / *Pool.kt   # CountryCatalog, EconomyScaler, NamePool, JobPool, AssetCatalog, PetCatalog, DatingPool, AchievementCatalog, ExamNames, FlavorInterpolator, IllustrationCatalog
    │       │   ├── content/                 # ContentPrefetcher, ContentCacheWorker/Scheduler + 10 cached repositories (Advice, Art, Book, CarMake, Insult, Quote, SpaceNews, Street, Trivia, Wanted)
    │       │   ├── events/                  # EventRepository (@Singleton, age-indexed filter + weighted random picker)
    │       │   ├── local/                   # MaishaDatabase (v34), DatabaseMigrations, CharacterDao/Entity/BackupEntity/Repository/SaveMapper, SlotAutosaveCoordinator, MaishaSaveCodec, AchievementDao/Entity/Repository, DailyLifeRepository, CollectionsRepository, ProceduralCacheDao/Entity, SettingsRepository, MetaBonusRepository, DatabaseHealth
    │       │   ├── model/                   # Immutable @Serializable models (Character, Stats, Education, Career, Finance, PersonalFinance, Asset, Crime, Person, Pet, Health, Lifestyle, Economic, Business, Politics, SocialMedia, DoubleLife, SocialEcosystem, RoutineDilemma, World, LegacyModels, Country, CountryFlavor, Avatar, LifeEvent, EventChoice, etc.)
    │       │   └── remote/                  # OkHttp clients (JsonHttpGateway, RandomUser, 10 flavor APIs) + PlayGamesService (v2 SnapshotsClient + Leaderboards)
    │       ├── di/                          # ContentModule, DatabaseModule, NetworkModule
    │       ├── domain/                      # Pure Kotlin domain engines, catalogs & value types/caps (55 files, incl. DynastyLegacySystems, Moments, DailyLifeEngine, CollectionsCatalog, AdPacingPolicy)
    │       ├── feedback/                    # AudioDirector (stage ambient + mood layer), FeedbackManager (SoundPool + VibrationEffect waveforms), PlayReviewManager (ReviewEligibilityPolicy), FeedbackReportExporter (FileProvider diagnostics), FeedbackTypes
    │       ├── notifications/               # NotificationHelper, NotificationScheduler, DailyReminderWorker, ContextualNudgeWorker, NudgeType
    │       ├── ui/
    │       │   ├── achievements/            # AchievementsScreen & ViewModel (125 achievements w/ RarityTier & progress)
    │       │   ├── avatar/                  # ProceduralAvatarPortrait (Canvas), AvatarRenderer, AvatarAssetMapper, AvatarPickerScreen, ExpressionResolver, EventNpcResolver
    │       │   ├── celebration/             # CelebrationOverlay (SMALL_SPARKLE vs FULL_CONFETTI), CelebrationType, CelebrationScale
    │       │   ├── charactercreation/       # CharacterCreationScreen, StatsCustomizationScreen, CharacterCreationViewModel
    │       │   ├── collections/             # CollectionsScreen & ViewModel (7-track gallery & Portrait Frame equipping)
    │       │   ├── components/              # Reusable sheets, boards, cards, HUDs, nav chrome (`BottomNav`, `LeftNavRail`, `TabActionBadges`), `FamilyCrestCanvas`, `FamilyPerksSheet`, `StoryScene` (`EventDialogStyled`, `StorySceneBackdrop`), dialogs
    │       │   ├── feedback/                # FeedbackEffect, FeedbackLocals
    │       │   ├── illustrations/           # StorySceneComposer, Indoor/OutdoorArtwork, AssetVectorLibrary, AssetProperty/VehicleArtwork, MaishaIllustrations
    │       │   ├── kit/                     # Reusable ui/kit/ library (LedgeCard, LedgeButton, SheetScaffold, ContextHeaderBanner, DesignedEmptyAndErrorStates, StatOrb/StatBar, Chips, SectionHeader, ListRow, InlineBanner, Skeleton, KitGalleryScreen, KitPreviews)
    │       │   ├── legacy/                  # AncestryScreen (Hall of Generations)
    │       │   ├── main/                    # LifeScreen, LifeChromeAndFeed, SimuSheet, ActionsScreen, FamilyScreen, CareerScreen, AssetsScreen, LifeViewModel, ArrestTrialDialog, EventDialog, formatters & UI helpers
    │       │   ├── moments/                 # ActiveMoment, MomentHost, MomentScenes (Canvas skill-based Moments <= 20s)
    │       │   ├── navigation/              # MaishaNavHost, NavAnimations
    │       │   ├── onboarding/              # OnboardingScreen & ViewModel
    │       │   ├── settings/                # SettingsScreen & ViewModel
    │       │   ├── share/                   # ShareCardComposable (4 templates), ShareCardData
    │       │   ├── slots/                   # SlotPickerScreen & ViewModel
    │       │   ├── splash/                  # SplashScreen (MaishaSplash + animated Canvas MaishaSunriseMark / MaishaSunriseSplashOverlay)
    │       │   ├── summary/                 # LifeSummaryScreen & ViewModel (7-beat documentary), LifeSummaryDocumentaryComponents, LifeSummaryFormatters, HeirSelectionScreen, CharacterStatsScreen
    │       │   └── theme/                   # Theme.kt (script-aware typography + RTL LayoutDirection), MaishaMotion.kt (motion tokens, IdleAnimationRegistry, containerTransform), MaishaTokens.kt (Light/Dark Tone tokens), Color.kt, Type.kt (Fredoka / SansSerif), AppIcons.kt, icons/
    │       └── util/                        # SerializationUtils, LocaleManager, FormatUtils, ClampUtils, EnglishOrdinals, HtmlEntities, ComposableToImage, ShareIntentHelper
    └── test/java/com/maisha/game/           # 141 test Kotlin files (958 passed / 1 pre-existing skipped / 169 XML suites): unit, balance simulation, audio, localization, serialization, Simu, Play compliance, content-coverage, benchmark, soak, Phase 3 material/contrast/illustration/Jua/nav-chrome gates, and Robolectric Compose UI tests
```

---

## 4. High-Level Architecture & Data Flow

```text
Compose UI (Screens, Tabs, BottomSheets, Dialogs)
   │  observes StateFlow<UiState> via collectAsStateWithLifecycle()
   │  emits user intents (onAgeUp, onApplyForJob, onVisitDoctor, ...)
   ▼
Hilt ViewModels (@HiltViewModel)
   │  LifeViewModel (main 5-tab loop, 5,797 lines), CharacterCreationViewModel,
   │  LifeSummaryViewModel, SlotPickerViewModel, SettingsViewModel, AchievementsViewModel, OnboardingViewModel
   │  coordinates coroutines, FeedbackCue emission, StatDeltaEvent floats, CelebrationType queue, Room persistence
   ▼
GameEngine (@Singleton Central Orchestrator, 1,969 lines)
   │  executes ordered yearly tick & delegates mid-year actions
   ▼
Pure Kotlin Domain Engines (NO Android Context / Compose / Room imports!)
   │  EducationEngine, CareerEngine, FinanceEngine, RelationshipEngine, HealthEngine, CrimeEngine,
   │  MortalityEngine, LegacyEngine, BusinessEngine, PoliticsEngine, SocialMediaEngine, RelocationEngine,
   │  LeisureEngine, SkillEngine, MiniChallengeEngine, DoubleLifeEngine, SocialEcosystemEngine,
   │  RoutineDilemmaEngine, YearQuestEngine, WeeklyChallengeEngine, BucketListEngine, MilestoneEngine,
   │  AchievementEngine, LifeArchetypeEngine, TraitEngine, WorldEngine, FamilyGenerator, PersonGenerator, YearRecapBuilder
   ▼
Data & Platform Layer
   ├── CharacterRepository & SlotAutosaveCoordinator (Room DB v34, 3 slots + rolling backups, debounced actions & onStop flush)
   ├── AchievementRepository (Room DB) & SettingsRepository / MetaBonusRepository (DataStore)
   ├── EventRepository (37 JSON packs + lazy events_<lang>/ overlays, age-indexed cache) & 10 Content Repositories (Room cache + JSON fallback)
   ├── BillingManager (Play Billing 8.0.0), AdManager (Unity Ads 4.21.0 w/ privacy flags) & PlayReviewManager (2.0.2)
   └── PlayGamesService / CloudSaveGateway (Play Games v2 cloud saves + conflict chooser) & NotificationScheduler (WorkManager)
```

---

## 5. Navigation, App Startup & Screen Architecture

### Startup Sequence (`MainActivity.kt` & `MaishaApplication.kt`)
1. `MaishaApplication.onCreate()` disables default `WorkManagerInitializer` in `AndroidManifest.xml` (uses `HiltWorkerFactory`), records `ColdStartTracker` start/end markers, and registers `ProcessLifecycleOwner` — keeping `EventRepository`, WorkManager scheduling, `PlayGamesSdk`, `ContentPrefetcher`, and `AdManager` strictly off the cold-start critical path.
2. `MainActivity.onCreate()` installs splash screen (`MaishaSplash`) backed by day/night `splash_background` colors (`#FBF8F3` in `values/colors.xml` and `#161412` in `values-night/colors.xml` so dark theme never flashes white) and vector adaptive/monochrome sunrise launcher icons, holds splash until `LocaleManager.applyLocale(...)`, `hasCompletedOnboardingSnapshot()`, and slot metadata are ready without awaiting event JSON parsing, renders the `< 1.2s` `MaishaSunriseSplashOverlay` matching `isSystemInDarkTheme()`, records `ColdStartTracker.markFirstInteractiveFrame()`, and triggers `MaishaApplication.scheduleDeferredStartupWarmup()` after the first frame (and preloads Unity Ads `1.5s` later).
3. `GameEngine.ensureEventsLoaded()` guarantees events are loaded on-demand before newborn intros or `ageUp()` if triggered before deferred warmup finishes.
4. `onResume()` calls `billingManager.refreshPurchases()` and updates `settingsRepository.updateLastOpenedTimestamp()`. `PerformanceTierMonitor` attaches `FrameMetrics` tracking during `onStart()`/`onStop()`.

### NavHost Routes (`MaishaNavHost.kt`)
| Route | Screen & ViewModel | Purpose |
|---|---|---|
| `onboarding` | `OnboardingScreen` / `OnboardingViewModel` | Interactive 3-step DataStore-backed onboarding (`onboarding_step` `0..2`): (a) tap any of 15 country flags to preview local exams, currency, and transit; (b) make a sample crossroads choice and watch `StatOrb` rings move; (c) preview the commemorative tombstone & 3-generation dynasty timeline. Skippable on every step -> `character_creation/0` |
| `slot_picker` | `SlotPickerScreen` / `SlotPickerViewModel` | Displays **Daily Life** UTC challenge card (`DailyLifeEngine`, deterministic daily character/seed, Day `#`, Streak + Weekly Freeze pill, Personal Best / share), 3 save slots (`0..2`, while `DAILY_SLOT_ID = 3` holds the active daily run) using `MaishaKitTheme` cards with `StageBackdropCanvas` headers, framed cached portrait, name, age, country flag, generation chip, net worth, last played, Alive/Deceased `StatusPill`, Legacy Points & `FamilyPerksSheet` entry, Achievements & **Collections** access cards, per-slot menu (**Continue**, **Summary**, **Export (.maisha)**, **Delete** with named `SheetScaffold` confirm), empty **New Life** cards, Restore Backup / Clear Corrupted recovery, and Play Games Cloud Sync + Conflict Chooser |
| `character_creation/{slotId}` | `CharacterCreationScreen` / `CharacterCreationViewModel` | Warm Sunrise **Birth Announcement Card**: Shuffle Life CTA, Name + Randomize (RandomUser API w/ NamePool fallback), Gender (`Male`/`Female`), live baby `ProceduralAvatarPortrait` (tap to cycle), Country picker `SheetScaffold` (15 nations w/ flags & flavor preview), **Born into** `FamilyCircumstance` (`Random`, `Modest`, `Comfortable`, `Wealthy` w/ 1-line consequence applied via starting values), **Born under...** starting Traits reveal (2 traits rolled from deterministic `GameRandom` + 1 free reroll), **Family Perks** (`FamilyPerksSheet` equipping up to 3 unlocked Legacy Perks), **Calendar Era** presets (`Born in 1990`, `Today`, `Near future` resolving `birthYear` and `WorldState`), `StartingStatArchetype` pills + custom stat `SheetScaffold`, and optional challenge `ScenarioPreset` drawer |
| `avatar_picker/{slotId}` | `AvatarPickerScreen` | Optional detailed avatar customization (shares parent `CharacterCreationViewModel`) |
| `stats_picker/{slotId}` | `StatsCustomizationScreen` | Optional custom stat point allocation screen (shares parent `CharacterCreationViewModel`) |
| `life/{slotId}` | `LifeScreen` / `LifeViewModel` | Primary 5-tab gameplay hub + overlays, sheets, and event modals |
| `life_summary/{slotId}` | `LifeSummaryScreen` / `LifeSummaryViewModel` | 7-beat animated life documentary (Tombstone w/ `FamilyCrestCanvas` + Beat-1-only Second Wind, Count-up Numbers, pure-Canvas Life Curve + `MilestoneEngine` pins, top-5 Highlights carousel, Family Portrait Montage, Legacy Ribbon & Epitaph + Legacy Points / `FamilyPerksSheet`, Inline Heir Selection submitting `LeaderboardIds.GENERATIONS` via `PlayGamesService`) with always-visible `Skip all` + complete dossier mode, and 4-template `1080x1920` Light/Dark share card suite (`Made with Maisha` footer) |
| `character_stats/{slotId}` | `CharacterStatsScreen` | Detailed character stats overview & Hall of Generations entry (shares `LifeViewModel` backstack entry) |
| `ancestry/{slotId}` | `AncestryScreen` | **Hall of Generations**: evolved `FamilyCrestCanvas` header, Dynasty Records trio (*Richest Ancestor*, *Longest-Lived*, *Most Children*), Family Estate & Heirloom Vault showcase (`ProvenanceEntry` chains), and enriched ancestor timeline cards |
| `achievements` | `AchievementsScreen` / `AchievementsViewModel` | Global 125-achievement trophy gallery w/ `RarityTier` pills, live progress bars, and `Collections` shortcut (persists across all slots/lives) |
| `collections` | `CollectionsScreen` / `CollectionsViewModel` | 7-track global **Collections** gallery (**Ribbons**, **Titles**, **Portrait Frames** w/ one-tap equipping, **Heirlooms**, **Countries**, **Careers**, **Endings**) with overall and per-track completion percentages (`CollectionsRepository`) |
| `settings` | `SettingsScreen` / `SettingsViewModel` | Reorganised into **6 sections** (**Sound**, **Appearance**, **Gameplay**, **Data**, **About**, **Privacy**) with a one-line description under every toggle (`Sound Effects`, `Haptics`, `Reduce motion` honoring system animator scale `0x`, `Prefer ISO Flag Codes`, `Notifications`), 6-language selector, **Appearance > Visual quality** (`Auto`, `High`, `Battery saver`), **Replay Guided Tour**, SAF single-slot `.maisha` export/import, debug-only **UI Kit Gallery** entry, privacy policy link, full data reset |
| `kit_gallery` *(debug only)* | `KitGalleryScreen` | Debug-only visual gallery rendering every `ui/kit/` component with Light/Dark theme, reduced-motion, and loading toggles (`Routes.KIT_GALLERY`, gated by `BuildConfig.DEBUG`) |

### Adaptive Main Gameplay Layout (`LifeScreen.kt` & `LifeChromeAndFeed.kt`)
`LifeScreen` checks `BoxWithConstraints` at **`maxWidth >= 600.dp`**:
- **Top Bar (`LifeTopBar`, 56dp):** Light/Dark token-backed bar featuring clickable avatar chip (opens `CharacterDossierSheet`), name, age badge, `CountryFlag`, cash badge (opens `FinancialBreakdownSheet`), Settings gear, and collapsed `MiniStatOrb`s with anchored `FloatingStatDeltaPill`s when the Hero collapses (`collapseFraction >= 0.5f`) or on non-Life tabs.
- **Compact Phones (`< 600.dp`):**
  - **Collapsing Hero Scene (`CompactLifeHeroScene`, `220.dp -> 0.dp`):** Driven via `NestedScrollConnection` inside a vertical `Column` above the `LazyColumn` so the hero never overlaps the feed (even on `640.dp`-tall screens). Combines `StageBackdropCanvas`, live mood-synced `PersonAvatar`, chapter title badge, and a 4–5 item `StatOrbRow` (`Health`, `Happy`, `Smarts`, `Looks`, plus conditional `Energy`/`Stress`) with `FloatingStatDeltaPill` overlays.
  - **Bottom Dock (`ActionDockWithCenterAge`, hidden while `currentEvent != null`):** Translucent Haze glass surface on `PerformanceTier.HIGH` (or solid surface on `PerformanceTier.LOW`) hosting 4 flanking tabs (`Career`, `Assets`, `People`, `Actions`) with live actionable count/dot badges (`computeTabActionCounts`) around a raised emerald 3D `CenterAgeUpTrigger` showing the next age (`Age ${currentAge + 1}`, disabled spinner while aging).
- **Tablets / Foldables / Landscape (`>= 600.dp`):**
  - Left `LeftNavRail` (68–84dp vertical spine) with actionable tab badges + `CenterAgeUpTrigger`.
  - On `MainTab.LIFE`, split pane with `WideLifeHeroPane` (hero portrait, `StatOrb`s, and net worth on the left) alongside `LifeTabContent` on the right; other tabs fill the right pane (`DockedStatStrip` removed from the dock across both layouts).
- **Incarceration Lock:** While `character.criminalRecord.currentlyIncarcerated == true`, `MainTab.CAREER` and `MainTab.ASSETS` are in `disabledTabs` and selection auto-resets to `MainTab.LIFE`.
- **Predictive Back & Nav Chrome (`AndroidManifest.xml`, `BottomNav.kt`, `LeftNavRail.kt`, `LifeChromeAndFeed.kt`, `SheetScaffold.kt`, `NavAnimations.kt`):**
  - `android:enableOnBackInvokedCallback="true"` enables system predictive back, paired with `NavAnimations.rememberPredictiveBackModifier` across `OnboardingScreen` & `SheetScaffold` (detent haptics via `HapticType.LIGHT_TAP`) plus predictive pop transitions (`predictivePopEnter`/`predictivePopExit`) on `MaishaNavHost`.
  - `ActionDockWithCenterAge`: Springing sliding tab indicator blob bound to tab height, `MorphingNavTabIcon` (outline-to-duotone filled bounce), `DockActionBadge` ring pop, and segmented **`PathMeasure` Year Ring** around `CenterAgeUpTrigger` synced via `computeYearRingProgress(...)` from `yearQuestProgress`, `Person.interactedTypesThisYear`, and yearly activity flags.
  - `LifeTopBar`: `MaishaSurface.GLASS` with diagonal gloss sheen (`LOW` solid fallback), scroll-reactive elevation fade-in, and 4-point Canvas coin gain sparkles.
- **Material System, 14 `MaishaContext`s, Procedural Art & `Jua` (`MaishaSurfaces.kt`, `MaishaContext.kt`, `JuaMascot.kt`, `DesignedEmptyAndErrorStates.kt`):**
  - `MaishaSurface` (`PAPER`, `ENAMEL`, `GLASS`, `METAL`, `STONE`, `CLOTH`) + 12 vector `MaishaPatterns` in `SurfaceAssetCache` (static single-pass on `PerformanceTier.LOW`); 14 domain `MaishaContext`s drive 3-layer parallax `ContextHeaderBanner`s and `LocalMaishaContext` sheet harmonization.
  - Pure-Canvas illustration library: 30-setting `StorySceneComposer`, 40+ `AssetVectorLibrary` archetypes, `DetailPassVisuals` (moss/cracks/engraved serif tombstones, hospital wristband & trait flip cards, Polaroid slots), and `PeopleAndCareerVisuals` (6-gen vine trees w/ minimap, dual-ring bond frames, dating plates, S-bend career roads).
  - Sunbird mascot `Jua` (`JuaPose`: `IDLE`, `WAVE`, `CELEBRATE`, `THINK`, `WORRIED`, `POINT`) rigged via `graphicsLayer` (static on `LOW`/ReduceMotion) on coach marks, 20 `DesignedStateScene`s, offline notices, streaks, and ad-free banners — **strictly forbidden** during sad/health/crime/death events and `INCARCERATED` states; zero bare `CircularProgressIndicator`s remain anywhere. See [`docs/UI_KIT.md`](docs/UI_KIT.md), [`docs/DESIGN_TOKENS.md`](docs/DESIGN_TOKENS.md), [`docs/FONT_LICENSES.md`](docs/FONT_LICENSES.md), and [`docs/RICHNESS_BEFORE_AFTER.md`](docs/RICHNESS_BEFORE_AFTER.md).
- **Coherent Motion & Age-Up Choreography (`MaishaMotion`, `NavAnimations`, `LifeChromeAndFeed.kt`, `LifeScreen.kt`):**
  - Peer tabs use directional shared-axis X transitions (`sharedAxisTabTransition`), `SheetScaffold` sheets emerge via `containerTransformSheetEntrance`, top-level `MaishaNavHost` routes cross via `fadeThroughEnter`/`fadeThroughExit`, age pills flip vertically (`ageFlipTransition`), and money/net worth/stat counters roll with `"tnum"` tabular numerals (`RollingMoneyText`, `RollingIntText`).
  - **900 ms Skippable Age-Up Beat (`AGE_UP_MAX_DURATION_MS = 900L`):** `CenterAgeUpTrigger` 3D press -> age flip (`120 ms`) -> staggered orb delta pills (`65 ms` offset per orb) -> `YearRecapFeedCard` slide-in (`300 ms`) + count-up; any tap anywhere on `LifeScreen` skips immediately to the settled frame, and `LocalReducedMotion` snaps instantaneously.
  - **Lifecycle-Gated Idle Layers (`IdleAnimationRegistry`, `rememberShouldRunIdleAnimation`):** Every `rememberInfiniteTransition` (`EdgeGlowOverlay`, `AppLoadingIndicator`, `AchievementSparkleBurst`) halts when the lifecycle drops below `STARTED` or under `LocalReducedMotion`, and `PerformanceTier.LOW` caps concurrently active idle layers at `2`.
  - **Overlays & Celebrations:** `GameNotificationHost` (top-center pill below HUD header), `EdgeGlowOverlay` (windfalls/crisis), and scaled `CelebrationOverlay` (`CelebrationScale.SMALL_SPARKLE` floating badge for stat/promotion/quest/bucket/fame milestones; `CelebrationScale.FULL_CONFETTI` strictly for unlocked achievements and major life milestones, capped at `10` particles on `LOW` tier and static under `LocalReducedMotion`).
  - **First-Life Guided Tour (`GuidedTourCoachCard` & `OnboardingTips`):** Sequential, non-blocking 4-step coach marks persisted in `DataStore` `seen_tip_ids` (`tour_age_up` -> `tour_stat_orbs` -> `tour_actions_tab` -> `tour_first_event` inside `StoryScene`); always skippable via `Skip tour`, auto-dismissible by interacting cleanly, never repeats, and resettable via **Settings > Gameplay > Replay Guided Tour**.
  - Full-screen `StoryScene` (`EventDialogStyled` + `StorySceneBackdrop`) uses a clean `tokens.scrim` backdrop across all performance tiers (`PerformanceTier.HIGH` and `LOW`) with no `Modifier.blur` pass behind events: Top 40% category-illustrated Canvas backdrop tinted by life era & country motif, overlapping NPC/player portrait, typewriter reveal with tap-to-complete (`LocalReducedMotion`-aware), sticky numbered `LedgeCard` choices with risk/profit/stat chips or gamble `?` icons and locked requirements, category-mapped `FeedbackManager` sound/haptic cues, TalkBack ordering (text before risk-announced choices), and in-screen Result card morphing with rolling stat deltas. See [`docs/PERF.md`](docs/PERF.md).

### Five Main Tabs & Stage Gating (`StageGatingUiTest.kt` verified)
1. **`LIFE` (`LifeTabContent` & `LifeChromeAndFeed.kt`):**
   - `YearRecapFeedCard`: Top feed card after Age-Up (`yearRecapFacts` / `yearRecapLines`) with animated count-up numbers and automatic scroll-to-top focus.
   - `GoalsRingRow`: Horizontal goal pills with animated progress rings for Weekly Challenge (`WeeklyChallengeSheet`), Year Quests (`YearQuestsSheet`), and Bucket Goal (`YearQuestsSheet` / Actions).
   - `ThisYearPrioritySection`: 2–3 stage-aware priority `ListRow` cards linking straight to exams, workplace actions, job search, side hustles, family care, or prison yard routines.
   - Story Feed (`parseLifeYearBlocks`, `JumpToAgeChipRow` for `age > 40`, `YearChapterHeader` `stickyHeader`, `YearStoryBubbleRow`): Sticky age chapter cards containing category-medallion story bubbles, parsed comma-safe `DeltaChip`s, gold milestone treatment, and the `JOURNAL_VISIBLE_CAP = 30` cap with `"Earlier years"` / jump-to-age auto-expansion.
2. **`CAREER` (`CareerScreen`):**
   - Strictly stage-gated:
     - **Incarcerated:** Shows "Career & School Suspended".
     - **Age 3–5:** Shows "Early Childhood" & `ChildhoodAptitudeCard`; hides Job Listings and Night School.
     - **Enrolled Primary/Secondary (ages 6–18):** Shows `AcademicDossierCard` ("School", featuring `SchoolStagePath` stepping stones with country exam gates from `CountryCatalog` + circular GPA ring gauge + effort selector + yearly pips), "Classmates, Teachers, Bully & Crush", School Clubs (`ClubProgressAndRivalPanel` 3-step `Member -> Officer -> Captain` track, Letter Jacket badge, Next Rival Match card), and Exams; hides University, Job Listings (except age 16+ part-time), and Night School.
     - **University Student:** Circular degree progress ring (`universityProgressPercent`), GPA trend badge, target honors standing, loan/scholarship status pill, year-by-year path, campus jobs, internships, mixers, office hours, exam cramming, and rivalry pranks.
     - **Adult Non-Enrolled / Secondary Dropout (age 18–59):** Hides School cards; shows "Night School & Trade Academy" (with "GED Open" badge if secondary incomplete), `CareerHeroCard` (6-rank road `Entry -> Mid -> Senior -> Lead -> Director -> Executive` mapping `JobLadder`'s 5 progression rungs, `SalarySparkline` trajectory across rungs/years, next-rank requirements checklist, and read-only `CareerEngine.projectPromotionOdds` meter) paired with the clickable `"What should I do this year?"` `CareerAdvisorPanel`, `JobOpportunityCard` (tilted arcade stamps: *HIRING NOW*, *COMPETITIVE*, *FAST TRACK*, *ON PROBATION*), `WorkplaceRosterSheet` (Supervisor -> You -> Coworkers org-chart hierarchy with mood expressions in `SheetScaffold`), `PipAlertCard`, `LicenseExams`, `BusinessProgressionCard`, `PoliticalCampaignBoard`, and `FameSocialMediaBoard`.
     - **Retired (`isRetired == true`, age 60+):** Renders `RetiredPensionDashboardCard` (annual/monthly pension payout, age, career roles legacy count) above eligible Politics; hides "Job Listings" and "Night School & Trade Academy".
3. **`ASSETS` (`AssetsScreen`, `AssetsChartsAndDiorama`, `MortgageConfiguratorSheet`, `AssetsDetailSheets`, `CountryFinanceSheet`):**
   - Wealth Dashboard top hero (`FinanceSummaryCard`): Net Worth, Liquid Cash, Annual Net Cash Flow, Credit Rating 300–850 (`age >= 16`), Economic Climate pill, Junior Trust Piggy Bank pill (`age < 18` or non-zero), and quick-action `TagChip`s.
   - Dependent minor protection (`age < 16` shows Dependent Minor card + Junior Trust Piggy Bank deposit CTA + Net Worth chart + `18+` age-locked Real Estate/Vehicles/Credit Line rows; hides adult debt/country finance quick actions `< 16`; `16–17` still age-locks Real Estate, Vehicles, Mortgages, and Credit Line `< 18`).
   - **My Place Interactive Canvas Diorama (`MyPlaceDioramaCard`):** Pure `drawWithCache` vector scene reflecting owned house tier (studio/cottage, townhouse, suburban home, luxury estate), parked cars/motorbikes, docked boats/yachts, and flying private jets, with `"Mortgage paid"` vs `"Mortgaged"` status badge and warm `"Rented Apartment"` empty state (`"Browse Homes"` CTA when `18+`); tapping objects in the scene or chips opens `SelectedAssetDetailSheet`.
   - **Canvas Charts & Credit Gauge (`drawWithCache` zero DrawScope allocations):**
     - `NetWorthHistoryChartCard`: renders `Character.yearSnapshots` (`YearSnapshot(age, netWorth, cash, health, happiness, smarts)`, recorded once per `ageUp`, capped at `120`) cleanly across `1`, `10`, and `90+` years.
     - `AllocationDonutCard`: breakdown across Cash, Savings, Portfolio, Property, Vehicles, and Debt with centered Net Worth figure.
     - `CashFlowWaterfallCard`: 6-bar waterfall (`Income`, `Tax`, `Living`, `Upkeep`, `Debt`, `Net`) + full `CashFlowLedgerSheet` trigger.
     - `CreditScoreGaugeCard`: 300–850 semicircular arc with tier labels (`Poor`, `Fair`, `Good`, `Excellent`) and live score drivers.
   - **Country Instrument Wallet Cards (`CountryInstrumentWalletCard` & `CountryFinanceSheet`):** Generic bank-wallet aesthetic with country flag and text instrument title (`SACCO / Chama`, `401(k)`, `Stocks & Shares ISA`, `UPI`, etc. — zero third-party logos or brand colors) on `SheetScaffold`.
   - **Shop Affordability Meter & Mortgage Slider (`WealthShopAssetCard`, `MortgageConfiguratorSheet`):** Shows country-scaled pricing (`EconomyScaler`), years-to-afford progress bar (`FinanceEngine.estimateAffordability`), and configurable down-payment % and term-length (10–30 yrs) sliders displaying live APR and yearly instalment (`FinanceEngine.calculateMortgageQuote` -> `purchaseWithMortgage`).
   - Migrated drill-down sheets in `AssetsDetailSheets.kt`: `RealEstateMarketSheet`, `VehiclesMarketSheet`, `MarketsSheet`, `LivingStandardSheet`, `SelectedAssetDetailSheet` (plus heirloom story/buff & provenance chains, and Family Estate preservation toggle for homes/`AssetType.LAND`), `CashFlowLedgerSheet`, `DebtLiabilitiesSheet`, plus `RemittanceSheet`, `DynastyVaultStoreSheet`, and `WillEditorDialog` (percentage split across living kin + Civic Charity `WILL_CHARITY_KEY`, Disinherit 0% button, and country progressive estate-tax preview from `EstateTaxCatalog`).
4. **`FAMILY` (`FamilyScreen`):**
   - Filterable (`ALL`, `FAMILY`, `FRIENDS`, `PETS`) segmented `TagChip` filter with a **List / Tree toggle** (`FamilyTreeCanvas`), using `MaishaKitTheme.tokens` (`LedgeCard`, `PersonCard`, `PetCard`) and cached `ImageBitmap` avatars (`rememberCachedAvatarBitmap` / `AvatarBitmapCache`).
   - Canvas Tree (`FamilyTreeCanvas`): renders generational pedigree rows (Parents, You + Spouse link + Siblings, Children, Grandchildren, optional Social Circle) with bond progress rings, greyed deceased portraits + neutral diamond memorial markers (zero emoji/religious symbols), hardware-accelerated drag pan (`graphicsLayer`) smooth for 30+ nodes on `PerformanceTier.LOW`, and `48dp+` tap overlays opening `PersonDetailSheet`.
   - Opens `PersonDetailSheet` (`SheetScaffoldContent`): large live portrait, personality `TagChip`s, Bond & Drama `StatBar`s, concise `"Last time: ..."` memory line, 3 most recent shared milestones from `Person.milestones`, chronological per-person timeline (`buildPersonTimelineChapters`), and 2-column action `LedgeCard` grid with circular Canvas cooldown rings replacing plain `"Used"` labels (`interactedTypesThisYear` anti-farming preserved).
   - `DatingMatchSheet` (`SheetScaffoldContent`): swipeable card deck (drag right to Ask Out, left to Pass, plus `>= 48dp` Pass / Ask Out `LedgeButton`s) displaying Looks, Smarts, Drama (`crazy`), occupation, salary tier, and a read-only compatibility hint (`datingCompatibilityHint`).
   - `SocialEcosystemPanel` (plus migrated `FeudManageDialog` & `AllianceManageDialog` on `SheetScaffold`): Community Standing progress bar, Family Heritage tag, and dedicated cards with explicit next-step `LedgeButton`s (`Make Peace` for rivals, `Connect` for mentors/benefactors, `Call In Favor` for alliances, `Resolve Feud` for feuds).
   - **Incarcerated:** Shows "Dating and hosting parties are unavailable while incarcerated." and hides "Find a Date".
5. **`ACTIONS` (`ActionsScreen`):**
   - `Suggested for you` live carousel at the top (derived from untreated conditions, low health, unused side hustles, idle skills, unused yearly leisure/volunteering) followed by four visual zones (**Care**, **Earn**, **Grow**, **Live**) with pure-vector Canvas `ZoneHeaderTile`s plus **Risk** (`Crime & Syndicate`, `Double Life`) behind its own collapsible zone tile (`RiskZoneGateTile`).
   - Unified `ActionCard` anatomy built on `LedgeCard` (`MaishaKitTheme.tokens` Light/Dark): icon medallion, title, 1-line outcome promise, energy cost pips, `PriceChip`, `RiskChip`, `AgeLockChip`/`LockedState` unlock reason, and `"Used this year"` badge.
   - All action hubs migrated to `SheetScaffold` (`Column + verticalScroll`, max 2 drill-down levels, inline or odds-in-words `ActionConfirmSheet` for destructive/risky actions, top-bar `FloatingStatDeltaPill`s + feed entries via `LifeViewModel`):
     - `ChildhoodActionsSheet`, `HealthWellnessHubSheet` (`HealthWellnessHub`), `LeisureLifestyleBoardSheet` (`LeisureLifestyleBoard`), `SkillsMasterySheet`, `SideHustlesSheet`, `LoveFamilyAdoptionSheet`, `RelocationBoardSheet` (`RelocationBoard`), `PhilanthropyGoalsSheet`, `CrimeHeistBoardSheet` (`CrimeHeistBoard`), `DoubleLifeSheet`, and `PrisonYardBoardSheet` (`PrisonYardBoard` — shown directly as the primary zone when incarcerated while hiding unavailable civilian zones).

---

## 6. Visual Design System & UI Conventions

### Semantic Design Tokens & Light/Dark Theme (`MaishaTokens.kt`, `Theme.kt`, `docs/DESIGN_TOKENS.md`)
All legacy backwards-named color aliases (`ObsidianBg`, `SlateNavyCard`, `OffWhitePrimary`, etc.) have been removed and replaced by semantic Light/Dark tokens (`LightMaishaKitTokens` & `DarkMaishaKitTokens`), exposed via `MaishaTheme.colors` and `MaishaKitTheme.tokens` (`LocalKitTokens`) and verified by `ContrastAndTokenAuditTest` (`>= 4.5:1` WCAG AA contrast, zero `Color(0x...)` literals outside `ui/theme/`):
- **Surfaces & Inks (`MaishaKitTokens`):** `canvas`, `surface`, `surfaceElevated`, `surfaceSunken`, `hairline` (`outline`), `outlineStrong`, `inkPrimary`, `inkSecondary`, `inkTertiary`.
- **Semantic Roles (`ToneColors`):** `neutral`, `brand`, `positive`, `warning`, `danger`, `info`, `muted`, `warm` (each carrying `container`, `onContainer`, `border`, `accent`, `pressed`, `ledge`, `onAccent`).
- **Stat & Pastel Roles:** `stats` (`health`, `happiness`, `smarts`, `looks`, `karma`, `energy`, `stress`, `relationship`, `condition`, `performance`) and `pastels` (`mint`, `honey`, `azure`, `rose`, `lavender`, `coral`, `teal`).
- **Non-Composable Constants (`Color.kt`) & Illustrations (`IllustrationPalettes.kt`):** Pure-Kotlin/unit-test semantic accents (`EmeraldCash`, `AmberWarning`, `CrimsonDanger`, `RoyalIndigo`, `TealPrimary`, `Stat*`) live in `Color.kt`; avatar, backdrop, diorama, and share-card palettes live in `IllustrationPalettes.kt`.
- **Typography (`Type.kt`):** Uses `Fredoka` (`res/font/fredoka.ttf`) with `fontFeatureSettings = "tnum"` everywhere; `TabularFigures` uses `FontFamily.Monospace` + `"tnum"` for jitter-free numbers.
- **Spacing, Radii & Elevation (`Theme.kt`):** `MaishaSpacing` (`xs=4.dp, sm=8.dp, md=12.dp, lg=16.dp, xl=24.dp`), `MaishaRadius` (`card=16.dp, button=14.dp, ageUp=22.dp, sheet=24.dp, avatar=20.dp`), `MaishaElevation` (`flat=0.dp, card=1.dp, raised=2.dp, overlay=8.dp, ledgeStroke=2.dp, ledgeOffset=3.dp`).

- **Typography & Illustration Assets (`FONT_LICENSES.md`, `IllustrationPalettes.kt`, `DetailPassVisuals.kt`, `JuaMascot.kt`):** Keep all colors inside `ui/theme/` and all art procedural Canvas/`ImageVector` (`app-release.apk` Phase 3 total delta strictly `< 2 MB`: `10,056,543 B -> 10,274,852 B`, `+218,309 B`). Secondary embossed shadow text in `EngravedStoneText` uses `clearAndSetSemantics {}` to avoid TalkBack duplicates, `Jua` is suppressed on sad/health/crime/death/prison contexts, and zero bare `CircularProgressIndicator`s exist in UI code.

### Procedural 2D Avatar Engine (`ui/avatar/`)
- **`ProceduralAvatarPortrait.kt`:** 100% offline Compose renderer scaled in a `100x100` coordinate space with hoisted static paths/palette caches and bounded 128-entry `AvatarBitmapCache` offscreen `ImageBitmap` reuse for scrollable list cards (`PersonCard`, `HeirSelectionScreen`, `SlotPickerScreen`); hero portraits draw live with zero per-frame `DrawScope` allocations.
  - Draws background gradient, back hair (omitted for `BABY`), sloped shoulders & outfit collar, neck + chin shadow, ears, stage-shaped head silhouette (`BABY`..`SENIOR`), skin shading & facial features (freckles/blush/etc.), nose, glossy eyes with catchlights, eyebrows, bezier mouth, contoured facial hair, front hair, eyewear, aging wrinkles/senior graying (`age >= 60` or `AgingDetails.GRAYING` blends hair 75% toward `#94A3B8`), and accessories.
  - **Hard Age Protection:** Facial hair requires `age >= 14 && stage != BABY && stage != CHILD`; `GAME_ENGINE` grows male facial hair only at `age >= 16`; `READING_GLASSES` blocked below age 14; babies hide all eyewear and hair.
- **`ExpressionResolver.kt`:** Resolves `Expression` (`HAPPY`, `SAD`, `ANGRY`, `SURPRISED`, `NEUTRAL`) from recent event outcomes, character stats (`happiness <= 30` -> `SAD`, `>= 70` -> `HAPPY`), NPC bond (`>= 65` -> `HAPPY`, `<= 35` -> `SAD`), event prompt tone, or interaction type.
- **`EventNpcResolver.kt`:** Maps `LifeEvent` tags/effect fields to a matching family NPC so full-screen `StoryScene` (`EventDialogStyled`) renders the right speaker's portrait and relation badge.

---

## 7. Data Models & Persistence Layer

### Key Models (`data/model/`)
- **`Character` (`Character.kt`):** Immutable root state for one playable life:
  - Core identity: `name`, `age`, `gender` (`MALE`, `FEMALE`, `NON_BINARY`), `stats: Stats`, `birthYear`, `alive`, `avatarConfig`
  - Citizenship & location: `countryCode`, `birthCountryCode`, `secondaryCountryCode`, `citizenships`, `currentVisa: VisaType?`, `visaYearsRemaining`, `hasDrivingLicense`, `relocationCount`, `yearsInCurrentCountry`, `lastRelocationAge`, `lastHolidayAge`, `relocationHistory`
  - Lineage & Perks: `will: Map<String, Int>?`, `generationNumber`, `ancestryHistory: List<AncestryEntry>` (16-field dynasty snapshots incl. `peakNetWorth`, `finalNetWorth`, `childrenCount`, `headlineOccupation`, `dominantTraits`, `ribbonName`, `heirloomsHeldCount`, `estateAssetsHeldCount`), `activeFamilyPerkIds: List<String>` (up to 3 equipped perks)
  - Logs & lists: `eventLog: List<String>` (newest-first, capped by `EventLogCap`), `family: List<Person>`, `assets: List<Asset>` (21 fields incl. `AssetType.LAND`, `catalogId`, `isFamilyEstate`, `familyHistoryNote`, `provenance: List<ProvenanceEntry>` capped at `20` via `ProvenanceCap`, and 16 cataloged heirlooms via `HeirloomLoreCatalog`), `pets: List<Pet>`, `activeConditions: List<HealthCondition>`, `skills: List<SkillProgress>`, `businesses: List<Business>` (16 fields incl. `founderName`, `founderGeneration`, `lineageHistory`), `activeYearQuests: List<YearQuest>`, `unlockedMilestoneIds`, `bucketList: List<BucketGoal>`, `yearSnapshots: List<YearSnapshot>` (annual checkpoints capped at `120` via `YearSnapshotCap`).
  - Sub-states: `education: EducationState`, `career: CareerState`, `criminalRecord: CriminalRecord`, `economicState: EconomicState`, `investmentPortfolioValue`, `lastPortfolioReturnPercent`, `savingsBalance`, `lastSavingsInterestPercent`, `lifestyle: LifestyleState`, `socialMedia: SocialMediaState`, `politics: PoliticalState`, `doubleLife: DoubleLifeState`, `socialEcosystem: SocialEcosystemState`, `finance: PersonalFinanceState`
- **`Stats` (`Stats.kt`):** `health`, `happiness`, `smarts`, `looks`, `karma` (hidden moral luck, default 50) all clamped `0..100`; `money` floored at `>= 0`.

- **Deterministic `GameRandom` (`GameRandom.kt`) & `TraitEngine` (`TraitEngine.kt`):**
  - Every domain engine routes stochastic draws through `GameRandom` (SplitMix64 counter-mode PRNG keyed per life by `Character.rngSeed` + `Character.rngDrawCount` and stamped onto immutable saves). Identical seeds with identical player choices replay bit-for-bit across runs and Room save/reload checkpoints.
  - **`TraitEngine` (30 canonical traits in `TraitCatalog.ALL` matching `EventTagRegistry.KNOWN_TRAIT_IDS`):** Every trait pairs at least one bonus and one meaningful trade-off across `EducationEngine` (study GPA/smarts gains), `CareerEngine` (hiring & promotion odds), `RelationshipEngine` (bond decay), `CrimeEngine` (crime success), `MortalityEngine` (illness/accident scaling), `FinanceEngine` (living expense scaling), and Schema 2.0 `trait:<ID>` gates; single-pass `TraitModifiers` prevents double-counting, and clamped bounds guarantee no trait pair locks progression gates. Lives start with 2 rolled traits + 1 free creation reroll, unlock/lose traits on milestones (e.g. prison release grants `HARDENED`, `applyLifecycleEvolution`), pass 1 parent trait to heirs via `LegacyEngine.createLegacyCharacter`, and surface in `CharacterCreationScreen`, `CharacterDossierSheet`, `PersonDetailSheet`, and `StoryScene` via shared `TraitUiHelper`.
  - **Unified Lifelong `Passion` (`Education.kt`, `PassionTier`):** Extends the 5 `ChildhoodAptitude` tracks (`4..10` yrs) into teen/adult `Passion` mastery (`practicePassion` at `11+` yrs in `CareerScreen` and `CharacterDossierSheet`) climbing `UNEXPLORED -> SPARK -> HOBBY -> DEDICATED -> VIRTUOSO -> MASTER`.
- **`WorldEngine` (`WorldEngine.kt` & `World.kt`) — Macro Timeline & Headwinds:**
  - Pure-Kotlin `WorldEngine` (`WorldCatalog.ALL_EVENTS`: 68 fictional global and country-scoped events covering tech eras, boom/bust cycles, droughts/floods, fuel shocks, power outages, housing booms, public-health waves, strikes, and generic election seasons; `>= 10` scoped events per country across all 15 `CountryCatalog` nations).
  - Links directly to `Character.economicState` climate rather than running a parallel cycle and exposes bounded read-only modifiers (`WorldModifiersReadOnly` via `WorldModifierProvider`) to `FinanceEngine` (cost-of-living `inflationIndex`, `propertyPriceMultiplier`, `vehiclePriceMultiplier`), `CareerEngine` (`sectorJobBias` via `WorldSectorCatalog`), and `MortalityEngine` (`healthRiskMultiplier`), plus bounded yearly mood deltas at age `>= 3`. Supports a `worldEnabled` toggle for deterministic balance harnesses.
  - **Real Calendar & Era Presets:** Characters track real calendar years (`Character.currentCalendarYear() = birthYear + age`) from Creation Era presets (`Born in 1990`, `Today`, `Near future`; heirs inherit calendar progression via `LegacyEngine`), active Era titles appear inside Hero chapter headers (e.g., *Climbing the Ladder · The Mobile Money Boom*), `WorldHeadlinesStrip` displays 1–2 yearly headlines on the Life Hub, and tapping opens `WorldHeadlineDetailSheet` (`SheetScaffold`) with offline localized reporting + optional cached wire dispatch from `SpaceNewsCatalog`.

### Room Database (`MaishaDatabase` v34) & DataStore
- **Entities:**
  - `CharacterEntity` (`character_save` table, `slotId` `0..2`): persists all `Character` fields (incl. `rngSeed`, `rngDrawCount`, `traitsJson`, `economicStateJson`, `doubleLifeJson`, `socialEcosystemJson`, `financeJson`, `yearSnapshotsJson`, `pendingEventsJson`, `worldStateJson`, `activeFamilyPerkIdsJson`) plus `triggeredEventIdsJson` and `lastSavedAtMillis`. See [`docs/PERSISTENCE_AUDIT.md`](docs/PERSISTENCE_AUDIT.md).
  - `CharacterBackupEntity` (`character_save_backup` table): stores the rolling last-known-good previous age-up snapshot (`MaishaSaveDocument` v1 JSON) per slot, never overwritten by corrupted saves. If a slot fails to load, `SlotPickerScreen` prioritizes **Restore Backup** above **Clear & Start Fresh**.
  - `AchievementEntity`, `ProceduralCacheEntity`.
- **Schema Export & Non-Destructive Migrations:** `@Database(version = 34, exportSchema = true)` exports schemas to `app/schemas/com.maisha.game.data.local.MaishaDatabase/` (`28.json`–`34.json`). `MaishaDatabaseFactory` omits `fallbackToDestructiveMigration` and applies `DatabaseMigrations.ALL` (`MIGRATION_28_29` through `MIGRATION_33_34`).
- **Save Resilience, Debounced Autosave & `onStop` Flush:** `SerializationUtils.json` configures `ignoreUnknownKeys = true`, `coerceInputValues = true`, `encodeDefaults = true`. `CharacterSaveMapper.safeDeserialize` falls back per column to defaults on schema drift rather than losing the slot. `SlotAutosaveCoordinator` wraps writes in Room transactions (`inTransaction` / `@Transaction`), debounces rapid completed actions (`250ms`) to coalesce fast taps, and immediately commits age-ups (capturing the rolling backup), resolved events, billing redemptions, relocations, and backgrounding flushes (`MainActivity.onStop()`, `ProcessLifecycleOwner` `ON_STOP`, and `LifeViewModel.onCleared()`).
- **Cloud Save Conflict Chooser & `.maisha` Portability:** `PlayGamesService` (`CloudSaveGateway`) checks signed-in Play Games snapshots (`maisha_slot_<slotId>`) against local Room saves and never overwrites silently when they differ — `SlotPickerScreen` shows `CloudConflictChooserDialog` (Device vs Cloud: name, age, country, net worth, last played). `MaishaSaveCodec` encodes/decodes versioned `.maisha` JSON files (`MaishaSaveDocument` v1) via permissionless Storage Access Framework under **Settings > Data Management**, prompting for confirmation before overwriting an occupied slot.
- **Trimming Caps on Save:** `CharacterRepository` trims `ancestryHistory` (`AncestryHistoryCap`, max `25`), `eventLog` (`EventLogCap`, max `150`), family milestones (`RelationshipMilestoneCap`, max `25`/person), and `yearSnapshots` (`YearSnapshotCap`, max `120` unique ages) during `toEntity(...)`.
- **Global Preferences (`SettingsRepository`):** `sound_enabled`, `haptics_enabled`, `reduce_motion` (combined with system `ANIMATOR_DURATION_SCALE == 0` in `Theme.kt` / `MainActivity.onResume()`), `language` (`en/sw/fr/pt/es/hi`), `has_completed_onboarding`, `seen_tip_ids`, `notifications_enabled`, `last_opened_timestamp`, `first_age_up_recorded`, `flag_emoji_fallback`, `earned_ribbon_ids`, `claimed_challenge_ids`, `dynasty_ad_free`, `dynasty_creator_pass`, `visual_quality_mode`.
- **Meta Retention, Daily Challenge & Collections (`MetaBonusRepository`, `DailyLifeRepository`, `CollectionsRepository`):** `age_up_count`, `install_timestamp_millis`, and `last_death_age_up_count` feed `AdPacingPolicy`; `second_wind_stat` (+8 stat bonus on next new life after watching rewarded ad on death); `LegacyPerksSnapshot` (persistent Legacy Points, unlocked perks, and up to `3` active Family Perks in `FamilyPerkCatalog`); DataStore `"daily_life_state"` tracks UTC Daily Life completions, consecutive streaks, forgiving 1/week freeze usage, Personal Best Day/Score, unlocked cosmetic IDs, and equipped Portrait Frame; DataStore `"collections_state"` aggregates player-wide discovered Ribbons, Titles, Frames, Heirlooms, Countries, Careers, and Death Causes.

---

## 8. The Master Simulation Loop (`GameEngine.kt`)

### `GameEngine.ageUp(character, triggeredEventIds, achievementProgress, slotId)` Sequence
1. **Guard:** If `!character.alive`, returns `AgeUpResult.NoEvent`.
2. **Pre-Tick Setup:**
   - Increments `age` (`previousAge -> nextAge`), `yearsInCurrentCountry`, cools down crime (`crimeEngine.coolDownYear`: `-20` heat, resets yearly crime/prison flags, `-15` inmate rivalry), resets career annual flags (`sideHustleDoneThisYear`, `workEffortThisYear`, `partTimeWorkedThisYear`, `energyRestedThisYear`), inserts `"── Age $nextAge"` header in `eventLog`.
   - `applyAvatarVisualEvolution`: Graying + wrinkles at `60+`, 35% teen hairstyle change at child->teen, 12% male facial hair at `age >= 16`.
   - `socialMediaEngine.resetYearlyFlags` + resets `lifestyle.socializedThisYear`.
   - `relocationEngine.tickImmigrationYear` (ticks visa expiry / deportation risk).
3. **Education & Career (SKIPPED if `incarceratedAtYearStart`):**
   - `educationEngine.tickSchoolYear` (ages school roster, decays unmaintained classmate bonds, **cleans up stale roster/clubs/stress/hearings once out of school**).
   - `educationEngine.enrollIfEligible` (auto-enrolls Primary age 6–12, Secondary age 14 if `kcpePassed == true`, skips if `expelled` or `droppedOutFrom != null`).
   - `processEducationProgression`: `advanceGrade` (Primary/Secondary) or `advanceUniversityYear`.
   - `careerEngine.finishStudentWorkYear` (residual part-time payout, clears role, recovers student energy).
   - `processCareerProgression`: `careerEngine.workYear` + `tickCareerTrackYear`.
   - `careerEngine.tickFameAndTalentYear`.
   - If `previousAge == 17 && nextAge == 18`: `educationEngine.evaluateAge18Crossroads` (sets `reached_adulthood_crossroads` & `completedYouthChapter`, lifts curfew to `24`).
4. **Finance (`processFinanceProgression` — exact sub-step order):**
   - `applyEconomicShift` -> `applyPortfolioMarketTick` -> `applySavingsInterest` -> `tickCountryInstrument` -> `unlockJuniorTrustAtAge18` -> `applyPension` -> `applyPetUpkeep` -> (if `assets.isNotEmpty()`: `applyUpkeep` -> `collectRent` -> `payMortgages` -> `degradeAssets`) -> `applyCostOfLiving` -> `tickStudentLoan` -> `tickCreditScoreAndCashFlow`.
5. **Business, Politics & Culture Shock:**
   - `businessEngine.processBusinessYear`
   - `politicsEngine.tickGovernance` (returns optional `impeachmentEvent`)
   - `applyCultureShockPenalty` (`-10` happiness during first 3 years after relocating abroad)
6. **Relationships, Pets, Health & Prison:**
   - `relationshipEngine.tickFamilyYear` (ages family, autonomous events like young-adult child starting career, decay notices) -> `tickPetsYear` -> `applySpouseRelationshipEffect(netWorth)`
   - `healthEngine.processHealthProgression` (drains untreated conditions + increments `yearsUntreated`, rolls new illnesses) -> `applyAvatarHealthVisuals` (auto-equips glasses if untreated Poor Eyesight)
   - If not incarcerated: `relationshipEngine.generateFriendshipOpportunity`
   - If incarcerated: `crimeEngine.serveYear`
7. **Event Resolution Priority Gate (first match wins):**
   - If `governanceTick.impeachmentEvent != null` -> impeachment event
   - Else if incarcerated -> `rollEvents` (only `requires_incarcerated` events pass `EventRepository`)
   - Else priority cascade:
     1. `resolveStatPressureEvent` (`health < 30`, `happiness < 30`, `smarts >= 85` in Secondary, `looks >= 85` at `age >= 16`)
     2. `resolveCareerEvent` (Downsizing -> Firing -> Promotion -> Job Flavor -> Office Politics)
     3. `resolveNewsEvent` (Space/Wanted news headlines)
     4. `resolveFameEvent` (Paparazzi / Endorsements)
     5. `resolveExpulsionHearingEvent` (when `detentionCountThisYear` hits threshold)
     6. `resolveGraduationCareerEvent` (University grad track offer)
     7. `resolveUniversityEnrollmentEvent`
     8. `resolveExamEvent` (refreshes schedule + builds exam prompt)
     9. Fallback `rollEvents`: `50%` = 0 events, `35%` = 1 event, `15%` = 2 events (may include `relocationEngine` offer + weighted random JSON events from `EventRepository`).
8. **Depth Systems (`applyGamifyDepthSystems`):**
   - Resets `skillShowcaseDoneThisYear`, calls `socialMediaEngine.syncFameTier`, `bucketListEngine.evaluate`, `milestoneEngine.checkNewUnlocks` & `applyUnlocks`, `doubleLifeEngine.ageUpDoubleLife`, `socialEcosystemEngine.ageUpSocialEcosystem`.
9. **Mortality & Achievements (`finalizeYear`):**
   - Runs `mortalityEngine.checkDeath` **last**. If `Died`, marks dead with `::DEATH:<CAUSE>::<flavor>` in `eventLog` and drops pending age-up event to `NoEvent`.
   - Captures `YearSnapshotCap.recordYear(finalCharacter)` (`YearSnapshot` once per age-up, capped at `120` unique ages).
   - If still `alive`, runs `achievementEngine.checkAchievements`.
10. **Retention Nudges (`scheduleNotificationNudges`):** Schedules WorkManager `ContextualNudgeWorker` (4h delay for `yearsUntreated >= 2`, 6h delay for unresolved `LifeEvent`).

---

## 9. Detailed Gameplay Systems & Domain Engines

### A. Character Creation & Scenarios (`CharacterCreationViewModel`, `LifeArchetypeEngine`)
- **5 `StartingStatArchetype`s:** `BALANCED` (75/75/75/75), `PRODIGY` (70/70/95/65), `ATHLETE` (95/80/60/80), `CHARMER` (70/85/65/95), `HUSTLER` (75/75/85/80), or Custom slider allocation. (`money=0, karma=50` fixed unless scenario modifies).
- **5 `ScenarioPreset`s (`LifeArchetypeEngine.applyScenarioPreset`):** `CLASSIC_BALANCED`, `ORPHAN_FROM_SCRATCH` (empty family + modest starting cash), `POLITICAL_DYNASTY` (`PROSPEROUS_DYNASTY` heritage + Junior Trust balance), `HARDCORE_ECONOMY` (starts in `EconomicClimate.RECESSION`), `UNDERWORLD_HUSTLE`.
- **Second Wind Bonus:** If watched rewarded ad after prior death, next created character receives `+8` to a random stat (`health`, `happiness`, `smarts`, or `looks`).

### B. Youth, Education, Clubs, University & Night School (`EducationEngine`)
- **Childhood Aptitudes (ages 4–10):** 5 tracks (`ATHLETICS`, `ARTS_MUSIC`, `TECH_TINKERING`, `ACADEMICS`, `STREET_HUSTLE`) with `aptitudeScore` (`0..100`) boosting club ranks, scholarships, and career alignment.
- **Middle/High School Cliques (ages 11–17):** `NERDS`, `JOCKS`, `REBELS`, `POPULARS`, `OUTCASTS` with `cliqueStanding` (`0..100`), mingling, secret notes, and clique-gated events (`requires_clique_<name>`).
- **Parental Trust & Curfews (ages 12–17):** Default curfew `21` (9 PM), trust `80`. Trust `>= 70` can extend curfew up to `23` (11 PM). Sneaking out risks `caughtSneakingOut` (-25 trust, curfew cut to 20 / 8 PM).
- **School Life & Roster:** `schoolPeople` (`CLASSMATE`, `BEST_CLASSMATE`, `BULLY`, `TEACHER`, `CRUSH`) lives on `EducationState`, **never** in `Character.family`. Limit: 1 academic + 1 social `SchoolActivity` per year. Misbehavior adds detentions -> expulsion hearing at 3 strikes (2 on probation) with `MERCY` / `DEFIANT` / `TRANSFER`.
- **School Clubs (ages 12–17):** `DEBATE`, `FOOTBALL`, `DRAMA`, `CODING`, `MUSIC`. Ranks `MEMBER` -> `OFFICER` (skill 40) -> `CAPTAIN` (skill 70). Letter jacket at skill 55; leadership actions (`leadClubStrategy`, `mentorClubJunior`), fundraisers, rivalry challenges.
- **Exams:** Primary exit exam at age 13 (`kcpePassed` gates Secondary enrollment at 14) and Secondary exit exam at age 17 (`kcseGrade` gates University via points threshold `>= 7` / C+). Supports `STUDY_HARD`, `STUDY_NORMAL`, `CRAM`, `CHEAT` (catch risks & expulsion).
- **University (7 `UniversityMajor`s):** `COMPUTER_SCIENCE` (4y->SOFTWARE), `LAW` (4y->LEGAL), `MEDICINE` (5y->MEDICAL), `BUSINESS` (3y->CORPORATE), `COMMUNICATIONS` (3y->ENTERTAINMENT), `ENGINEERING` (4y->SOFTWARE), `NURSING` (4y->MEDICAL). Funding: `CASH`, `LOAN`, `SCHOLARSHIP`. International students pay `3.5x` tuition. Campus work-study, internships, mixers, professor office hours, all-nighters, rivalry pranks. Honors (`CUM_LAUDE`..`FIRST_CLASS`) trigger post-grad `CareerTrack` offers.
- **Adult Night School & Trade Academy:**
  - `earnAdultSecondaryDiploma` (age `19+`, Kenya base fee `18,000`): Clears `droppedOutFrom` and grants secondary diploma (`kcseGrade = "B"`).
  - `earnTradeCertificate` (age `18+`): 5 accredited `TradeCertificate`s (`AUTOMOTIVE_TECH`, `ELECTRICAL_SYSTEMS`, `CULINARY_ARTS`, `IT_CLOUD_BOOTCAMP`, `CONSTRUCTION_FOREMAN`) unlocking specialist jobs (`+8%` pay), max 1 adult program per year (`nightSchoolAttendedThisYear`).

### C. Careers, Workplace Politics, Licenses & Talent (`CareerEngine`, `SocialMediaEngine`)
- **Job Eligibility & Market (`JobPool`):** Local + universal jobs + sponsored foreign work-visa jobs (`id@CC` for degree roles). Requires `age >= 18` (or `MIN_MILITARY_AGE = 18` for military, bypassing school), optional `hasDrivingLicense`, `minFollowers`, `skillBypass`, `CareerLicense`, or `TradeCertificate`.
- **Job Interview & Ladders:** Applying opens a 2-question `JobInterviewSession` (`CareerEngine.INTERVIEW_*` questions + smarts/happiness/criminal record bonus; score >= 35 hires). Jobs climb 5-rung `JobLadder` titles across families (`SOFTWARE`, `MEDICAL`, `LEGAL`, `CORPORATE`, `EDUCATION`, `MEDIA`, `SERVICE`, `MILITARY`, `GENERAL`).
- **Workplace Roster & PIPs:** `workplaceRoster` has Supervisor (`strictness`, `competence`) + Coworkers (`interactedThisYear` anti-farming). Actions: `SCHMOOZE`, `ASK_RAISE`, `ASK_PROMOTION`, `COLLABORATE`, `PRANK` (35% backfire), `REPORT_HR`, `OFFICE_ROMANCE`, `MENTOR_REQUEST`, `PITCH_PROJECT`. Low performance triggers PIPs (`onPip`), recoverable via `workPipDeliverable` or `rebutPipWithHR`.
- **Professional Licenses (age `21+`):** 5 `CareerLicense`s (`MEDICAL_BOARD`, `BAR_EXAM`, `ENGINEERING_CHARTER`, `FLIGHT_COMMERCIAL`, `EXECUTIVE_MBA`) unlocking premier 1.85M–2.4M base salary jobs.
- **Student Part-Time & Side Hustles:** 6 `PartTimeJob`s (age `16+`) consume `energyLevel` (`0..100`, recovers `+40/yr` or `+28` via `restToRecoverEnergy`). Side hustles unlock at age `14+`.
- **Creator Economy (`SocialMediaEngine`):** Age-gated account creation; 5 `FameTier`s (`UNKNOWN`, `LOCAL` 1k, `REGIONAL` 10k, `NATIONAL` 100k, `GLOBAL` 1M); Verified at threshold; `reputation` >= 85 + 1k followers grants Organic Momentum (`+5%/yr`); `creatorBurnout` >= 80 penalizes growth/happiness. Actions: Post, Brand Sponsorship, Collaborations, Digital Detox (`-35` burnout), Monetize Ads (`100k+`), Drama PR.
- **Career Tracks & Talent (`CareerTrack`):** `ENTERTAINMENT`, `PRO_SPORTS`, `MEDICAL`, `LEGAL`, `SOFTWARE`, `CORPORATE` (`trackLevel 0..3`, `athleticism`, `musicalTalent`, `fame`, endorsements, paparazzi).

### D. Entrepreneurship & Politics (`BusinessEngine`, `PoliticsEngine`)
- **Startups (`BusinessEngine`):** Max 3 active businesses; 5 `CompanyStage`s (`BOOTSTRAP`, `SEED`, `GROWTH`, `EXPANSION`, `ENTERPRISE`). Climate-aware `calculateAnnualBurn` (higher during `INFLATION_SURGE`). Founder actions (1/yr per company): `launchProductService`, `scaleExpand`, `pivotBusiness`, `raiseCapital` (-15% equity dilution if >= 25%), `sellBusiness`, `liquidateBusiness`, and **`hireFamilyMember`** (boosts morale, quality, headcount, and family bond!).
- **Politics (`PoliticsEngine`):** Citizens with clean record meeting smarts/net-worth thresholds run for `MAYOR`, `GOVERNOR`, or `PRESIDENT` with a `CampaignAgenda` (`INFRASTRUCTURE`, `EDUCATION`, `HEALTHCARE`, `TAX_RELIEF`, `ANTI_CORRUPTION`). Campaign loop: Rally, Fundraise, Election Day (`>= 50%` vote share wins 4-year term). In office: State Addresses, Signature Reforms, `TaxPolicyType` (`TAX_CUTS` / `WEALTH_TAX`), Scandal response (conflict-of-interest heat spikes if holding business + `TAX_CUTS` or active `DoubleLife` secret!), and Impeachment risk if approval `< 35%` or high scandal.

### E. Personal Finance, Credit, Mortgages, Country Vehicles & Store (`FinanceEngine`, `BillingManager`)
- **Credit Score (`300..850`, default `650`):** Drives `CreditRatingTier` (`EXCELLENT` 750+, `GOOD` 670+, `FAIR` 580+, `POOR` < 580), mortgage eligibility (`>= 500`), down-payment floor (10%/20%/25%/40%), APR (5.5%–12.0%, discounted up to `-0.5%` for `PILLAR_OF_SOCIETY`), and revolving credit line limit.
- **Revolving Credit Line & Bankruptcy:** Adults can `drawCreditLine` and `repayCreditLine`; unpaid balances compound APR annually and auto-draft 15% minimum service (`-20` credit on shortfall). `declareBankruptcy` clears unsecured credit line & mobile overdraft, liquidates vehicles (keeps primary home!), resets credit score to `340`, and sets `yearsSinceBankruptcy = 0` (clears after 5 years).
- **4-State Macro Cycle (`EconomicClimate`):** `BOOM`, `STEADY`, `INFLATION_SURGE`, `RECESSION` (custom `EconomicClimateSerializer` maps legacy `NEUTRAL` -> `STEADY`, `BUST` -> `RECESSION`). Modifies asset values, upkeep (`1.35x` in inflation), rental yields, savings interest, and layoff rates.
- **Multi-Asset Portfolio & Savings:** `PortfolioAllocation` (`indexEtfPercent`, `equitiesPercent`, `bondsPercent`, `venturePercent`, must sum to 100%) + `PortfolioStrategy` (`CONSERVATIVE`, `BALANCED`, `AGGRESSIVE`) + 8-year `portfolioReturnHistory` + 4% bond coupon yield in `AnnualCashFlow`. Minors (0–17) use `juniorTrustBalance`, unlocking automatically at age 18.
- **Real Estate, Rentals & Servicing:** 30-year fixed mortgages (`prepayMortgagePrincipal` adds `+15` credit, `+25` full payoff), rental leasing (`rentOutProperty`/`evictTenant`), home renovations (0–3 levels), preventative `serviceAsset` (grants annual immunity to wear & critical failures). Net worth deducts mortgage balances!
- **15 Country Financial Instruments & Overdrafts:** `CountryCatalog.financeProfileFor(code)` defines each country's local savings/investment vehicle (e.g., KE `SACCO / Chama` + mobile overdraft limit, NG `T-Bills`, ZA `Stokvel`, EG `Shahadat El-Estesmar`, US `401(k)/Roth IRA`, CA `TFSA/RRSP`, GB `ISA`, FR `Livret A`, DE `Festgeld`, IN `PPF`, JP `NISA`, PH `Pag-IBIG MP2`, ID `Deposito & Arisan`, BR `Tesouro Selic`, MX `Cetes Directo`).
- **Remittances & Relocation FX:** `EconomyScaler.convertCurrency` translates wealth across moves; expats can `remitMoneyHome` to strengthen family bond, happiness, and karma.
- **Play Billing Store (`BillingManager`):** Consumables (`dynasty_cash_starter` 100k KE base, `dynasty_cash_fortune` 500k, `dynasty_cash_tycoon` 2.5M — scaled by `EconomyScaler` at redemption) and non-consumable unlocks (`unlock_ad_free`, `unlock_creator_pass`).

### F. Relationships, Social Ecosystem & Double Life
- **`RelationshipEngine`:** Generates parents/siblings (`FamilyGenerator`), mixed-heritage children when parent/partner countries differ, dating candidates (`DatingPool` + `DatingMatchSheet`), progression (`CASUAL` -> `EXCLUSIVE` -> `ENGAGED` -> `MARRIED`), 3 wedding venue tiers, prenups (acceptance driven by partner `crazy` & `karma`), adoption, autonomous NPC career/life ticks, pet care/mortality, and **`interactedTypesThisYear` anti-farming guard**.
- **`SocialEcosystemEngine`:** 5 `CommunityStandingTier`s (`PILLAR_OF_SOCIETY` 80+..`NOTORIOUS_PARIAH` <25) granting up to `+15%` hiring bonus & `-0.5%` mortgage APR; `FamilyHeritageTag`s; `FamilyFeud` (`OFFER_OLIVE_BRANCH`, `ESCALATE_FEUD`, `LEGAL_INJUNCTION`; intensity >= 30 inherited by heirs); `FamilyAlliance` benefactor favors (`CAREER_RECOMMENDATION`, `FINANCIAL_BACKING`, `COMMUNITY_DEFENSE`); rival reconciliation.
- **`DoubleLifeEngine`:** 5 `SecretIdentityType`s (`UNDERCOVER_SYNDICATE`, `SECRET_ROMANCE`, `HIDDEN_CREATOR`, `SHADOW_OPERATOR`, `BLACKMAIL_VAULT`). Manage `exposureRisk`, `suspicionLevel`, `alibiStrength` via `plantAlibi`, `scrubTracks`, `exploitSecret`, `comeClean`; handle `SecretConfrontation` (`DOUBLE_DOWN`, `BRIBE_SILENCE`, `CUT_TIES_VANISH`, `CONFESS_FALLOUT`).

### G. Crime, Courtroom, Prison & Interactive Mini-Challenges (`CrimeEngine`, `MiniChallengeEngine`)
- **Police Heat & Heists:** `heatLevel` (`0..100`) decays `-20/yr` or via `layLow` (`-35`) / `bribeInformant` (`-60`). Street crimes (`PICKPOCKET`, `SHOPLIFT`, `FRAUD`, min age 14 in engine / 16 in UI) and 9 `CrimeTarget`s (`BURGLARY_*`, `GTA_*`, `HEIST_*` 18+) support advance `caseTarget` (`+20%` odds, `+5` heat).
- **Bail & Trial (`ArrestTrialDialog`):** When `awaitingTrial`, `postBail` lowers heat (`-20`) & adds `+8%` acquittal odds (blocked at `heatLevel >= 95`). Pick 3 `LawyerTier`s (`PUBLIC_DEFENDER`, `AVERAGE`, `EXPENSIVE`) x 4 `TrialDefenseStrategy` options (`PLEAD_NOT_GUILTY`, `CHALLENGE_EVIDENCE`, `PLEA_BARGAIN` halving sentence exposure, `CHARACTER_APPEAL`).
- **Prison Yard:** `PrisonActivity`: `WORK_DETAIL`, `LIBRARY`, `EXERCISE`, `GOOD_BEHAVIOR`, `PRISON_YARD_GANG` (`YARD_SYNDICATE`, `LIFER_CREW`, `BLOCK_BROTHERHOOD`), `PAROLE_HEARING_APPEAL` (>= 33% served, 0 infractions), `PRISON_ESCAPE_ATTEMPT`.
- **4 Interactive Mini-Challenges (`MiniChallengeEngine`) & 7 Skill-Based `Moment`s (`Moments.kt`, `MomentHost`, `MomentScenes`):**
  1. `ExamSprintMoment` / `ExamFocusChallenge`: Upgraded 3-question rapid-fire Canvas Exam Sprint (`<= 20s`, accuracy + speed + traits), plus fallback `ExamFocusDialog`.
  2. `HeistNerveMoment` / `CrimePushLuckSheet`: Up to 3 escalating heist rounds on `SheetScaffold` with up-front high-stakes warning banner, Canvas stealth nerve gauge + tumblers, safe `Cash Out`, accessible `"Hold steady"`, haptics/sound, and `Auto-resolve`.
  3. `JobInterviewMoment` (`JobInterviewDialog`): Timed 2-question panel interview Canvas scene (`<= 20s`) before concluding hire/rejection.
  4. `DrivingTestMoment` (`RelocationBoard`): 3-lane Canvas swipe obstacle course (`<= 18s`) with accessible Move Left/Right buttons.
  5. `HaggleMoment` (`AssetsScreen` purchases): Timing slider against 3-segment NPC patience meter (`<= 15s`) for up to `18%` purchase discount with `"Offer steadily"` accessible alternative.
  6. `DatingBanterMoment` (`DatingMatchSheet`): 4-round banter exchange filling the Canvas Chemistry meter (`<= 18s`) with live portrait mood updates.
  7. `BusinessPitchMoment` (`BusinessEngine.raiseCapitalWithPitch`): Stack pitch arguments foundations-first onto a Canvas tower (`<= 20s`) to lower dilution (`10%–18%`) and lift valuation.
  - All 7 Moments share pure Kotlin `Moment<I>` scoring (`score 0..1` blended with stats & single-pass traits), DataStore-backed first-time tutorial cards (`MomentKind.ALL_TIP_IDS`), `Auto-resolve` (stats-only, slightly lower average than manual play), haptic/sound cues via `FeedbackManager`, and accessible alternatives for every gesture.
  - Additional challenge modes: `NegotiationChallenge` (salary raise/promotion/prenup/bully/expulsion) and 4x4 tactical `PrisonBreakSession`.

### H. Routine Dilemmas, Health, Leisure, Relocation, Mortality & Legacy
- **`RoutineDilemmaEngine`:** Bite-sized snap decisions in 4 `RoutineCategory` types (`COMMUTE`, `WORK_STUDY`, `WEEKEND_SPLURGE`, `FAMILY_DINNER`) interpolated with `{transportMode}` / `{moneyApp}` and country-scaled stakes.
- **`HealthEngine`:** Strictly shields infants **age 0–2** (`0` cost, `95%` cure rate, zero illness onset `< 3`). Acute + chronic conditions (`Type 2 diabetes`, `Hypertension`, `Asthma`, `Arthritis`) drain health yearly and increment `yearsUntreated`. 4 `CareTier`s: `PUBLIC_CLINIC`, `PRIVATE_HOSPITAL` (`{privateHospital}`), `ALTERNATIVE_MEDICINE` (+Happiness/+Karma), `MENTAL_WELLNESS`. 4 annual subscriptions: `GYM`, `DIET`, `THERAPIST`, `HEALTH_INSURANCE`.
- **`LeisureEngine` & `RelocationEngine`:** 4 leisure boards (including asset-gated `YACHT_DAY` & `PRIVATE_JET_TRIP`). `RelocationEngine` handles driving tests (age 18+), visa renewals, 5-year naturalization for dual citizenship, and PPP emigration across 15 countries.
- **`MortalityEngine`, `LifeArchetypeEngine` & `LegacyEngine`:**
  - Death rolls in order: `ACCIDENT` -> `HEALTH_FAILURE` (< critical health) -> `ILLNESS` (< low health) -> `CHRONIC` (untreated severity >= 2 & `yearsUntreated >= 3`) -> `OLD_AGE`. High karma (`> 80`) grants a Karma Miracle survival chance.
  - Evaluates 9 `LifeRibbon`s (`LOADED`, `FAME_ICON`, `CUNNING`, `SCANDALOUS`, `SAINT`, `ACADEMIC`, `FAMILY_ANCHOR`, `WORKAHOLIC`, `MEDIOCRE`), 9-era Dynamic Chapter Titles (`0..2` through `66+`), Evocative Epitaphs, Legacy Stamps, Monument Highlights, and pure documentary helpers (`scoreLifeHighlights`, `buildLifeCurve`, `extractMilestonePins`) for short infant lives and multi-decade careers.
  - `LegacyEngine` & `DynastyLegacySystems`: validates custom 100% wills across living kin + Civic Charity (`WILL_CHARITY_KEY = "__CHARITY__"`), applies disinherited adult heir `-12` bond + `GRUDGE` milestone, computes progressive country-specific estate duty via `EstateTaxCatalog` (exempting charity & preserved holdings) and schedules 3-step Schema 2.0 contested-will chains (`CONTESTED_WILL_START_EVENT_ID`), preserves `isPreservedAcrossGenerations()` holdings (`HOUSE`/`AssetType.LAND` designated Family Estate & `16` `HeirloomLoreCatalog` items w/ `ProvenanceEntry` logs & passive buffs), continues `Business` multi-generation lineage (`founderName`, `founderGeneration`, `lineageHistory`), evolves deterministic `FamilyCrestResolver` vector crests (tiers `1..5`, shapes `HEATER/CLASSIC/DIAMOND/ROUNDEL`, divisions `PER_PALE/CHEVRON/QUARTERED/SALTIRE/BANDED`) rendered on Canvas by `FamilyCrestCanvas`, applies up to `3` active `FamilyPerkCatalog` Family Perks (8 total), builds rich 16-field `AncestryEntry` records for Hall of Generations (`AncestryScreen`), and computes `generationsSustainedScore` (`LeaderboardIds.GENERATIONS`).
- **Progression (`YearQuestEngine`, `WeeklyChallengeEngine`, `BucketListEngine`, `AchievementEngine`):**
  - 30 `YearQuestKind` annual goals, 8 rotating 7-day `WeeklyChallenge`s (claim persisted in `SettingsRepository`), 3-slot `BucketGoal` commitments, and 43 global `Achievement`s.

---

## 10. Narrative Events & Localization Pipeline

### Event Engine (`EventRepository.kt` + Schema 2.0, 37 Packs, 1,432 Events + Localized Overlays)
All packs live in `app/src/main/assets/data/events/` and are explicitly loaded in `EventRepository.loadAllFromAssets` (see [`docs/EVENT_COVERAGE.md`](docs/EVENT_COVERAGE.md)), with lazy per-language overlays in `assets/data/events_<lang>/` (`events_sw/starter_events.json` holds 15 Swahili starter overlays):
`starter_events.json` (29), `education_events.json` (35), `school_life_events.json` (24), `career_events.json` (46), `wave4_workplace_events.json` (9), `wave4_side_hustle_events.json` (7), `wave4_hobbies_events.json` (8), `relationship_events.json` (48), `wave4_love_sex_events.json` (7), `wave4_children_events.json` (8), `finance_events.json` (54), `crime_events.json` (22), `wave4_crime_events.json` (7), `midlife_events.json` (25), `general_events.json` (189), `holiday_events.json` (19), `legacy_events.json` (10), `wave3_events.json` (15), `narrative_arcs_events.json` (67), `wildcard_twists_events.json` (45), `universal_wave5_events.json` (150), `wave5_consequences_events.json` (8), plus 15 country/world pack files (`wave5_{br,ca,de,eg,fr,gb,id,in,jp,ke,mx,ng,ph,us,za}_events.json`, 40 events each: 20 local + 20 `_world` fallback twins).

- **Event Schema 2.0 Engines:** `EventConditionEngine` (`choice.requires`: `skill:`, `trait:`, `stat:`, `cash`, `flag:`, `asset:`, `relation:`, `age`, `country`, `!` negation), `EventOutcomeResolver` (`choice.outcomes`, `+N if <cond>` weight modifiers, `visibleOdds` risk word `Safe`/`Risky`/`Long shot`), `TargetRoleResolver` (`event.target`: `parent`, `spouse`, `bestFriend`, `friend`, `sibling`, `boss`, `rival`, `child`), `karmaEffect`, `skillXp`, and `choice.schedules` -> persisted `Character.pendingEvents` (shown spoiler-free under Dossier -> Loose threads). Quality gate enforced by `EventContentLintTest` and `./gradlew lintEvents`.

- **Age Index:** Pre-indexed `Array<List<LifeEvent>>` up to `maxOf(maxAge, 120)`.
- **Karma Weighting:** `karma > 80` multiplies `positive` weight by `1.5x` (`negative` `0.65x`); `karma < 20` flips it.
- **Supported Gate Tags:**
  - Lifecycle/System exclusions: `one_time`, `exam_system`, `career_system`, `relocation_system`, `politics_system`
  - Storyline chaining: `requires_event_<id>`, `conflicts_with_event_<id>`, `requires_flag_<flag>`, `conflicts_with_flag_<flag>`, `requires_aptitude_<apt>`, `requires_clique_<clique>`
  - State gates: `education`, `requires_job`, `requires_military`, `requires_vehicle`, `requires_business`, `requires_office`, `requires_social_media`, `requires_skill_<TYPE>_<LEVEL>`, `requires_incarcerated`, `holiday` (3-yr cooldown)
  - Finance gates: `finance` (net assets or >= 50k threshold), `requires_rental`, `requires_portfolio`
  - Relationship gates: `relationship`, `requires_spouse`, `requires_married`, `requires_child`, `requires_parent`, `requires_child_school_age` (5–7), `requires_child_toddler`, `requires_child_primary`, `requires_child_teen`, `requires_single`, `requires_friend`, `requires_best_friend`, `requires_enemy`, `requires_pet`, `requires_mixed_heritage`, `requires_mixed_heritage_child`
  - Relocation gates: `requires_relocation`, `requires_expat`, `requires_non_citizen`, plus `restrictedToCountry`
  - Effort & Tone tags: `study_effort`, `work_effort`, `positive`, `negative`
  - Content Comfort & Safe Messaging tags (`ContentSafetyCatalog`, [`docs/CONTENT_SAFETY.md`](docs/CONTENT_SAFETY.md)): `content_violence_crime`, `content_mature_romance`, `content_substance_use`, `content_death_self_harm`, `content_self_harm_support` (filtered by **Settings > Content comfort** in `EventRepository` and `GameEngine`, enforced by `ContentSafetyAuditTest`). When `content_self_harm_support` / crisis support applies, `StoryScene` displays a **Need support?** link to `https://findahelpline.com` without graphic method descriptions.

### Country & Schema 2.0 Placeholders (`FlavorInterpolator.kt`)
Always use placeholders instead of hardcoding national terms in universal events:
`{transportMode}`, `{moneyApp}`, `{primaryExam}`, `{secondaryExam}`, `{greeting}`, `{holidayName}`, `{holidayDescription}`, plus Schema 2.0 tokens `{name}`, `{npcName}`, `{partnerName}`, `{employer}`, `{city}`, `{currency}`.

### UI Localization, Plurals, Per-Script Typography & RTL Support
`LocaleManager` supports 11 languages (`en`, `sw`, `fr`, `pt`, `es`, `hi`, `ar` RTL, `de`, `id`/`in`, `ja`, `fil`/`b+fil`) via `normalizeLanguageCode` and `android:supportsRtl="true"` (`isPseudoLocalesEnabled = true` in debug). Every locale ships a dedicated `plurals.xml` (26 plurals keys incl. Arabic 6-form CLDR `zero/one/two/few/many/other`). `Type.kt` and `Theme.kt` apply per-script typography (`FontFamily.SansSerif` for `NON_LATIN_SCRIPT_LANGUAGES = {"ar", "hi", "ja"}`, `Fredoka` for Latin scripts) via `LocalMaishaFontFamily` and `LocalLayoutDirection` (`Rtl` when Arabic). `FormatUtils` uses `ThreadLocal` `NumberFormat` and locale-aware currency/compact formatting. `scripts/backfill_translations.py --coverage-only` audits strings, plurals, placeholders, and event coverage offline (`docs/EVENT_TRANSLATION_COVERAGE.md` + `docs/translation_review_queue.json`). All user-visible UI strings must go into `app/src/main/res/values/strings.xml` first.

---

## 11. Platform Services, Audio/Haptics, Ads & Notifications

- **Unity Ads (`ads/` & `AdPacingPolicy`):** `AdManager` wraps Unity Ads `4.21.0` (`GAME_ID = "6237472"`, placements `Interstitial_Android`, `Rewarded_Android`, `Banner_Android`) and calls `applyPrivacyPreferencesFromRepo()` / `applyPrivacyMetadata()` before `UnityAds.initialize` to set `UnityAds.userConsent`, `UnityAds.nonBehavioral`, and `MetaData` (`gdpr.consent`, `privacy.consent`, `user.nonbehavioral`, `privacy.useroveragelimit`) matching Settings **Privacy > Personalized ads (EEA/UK)** and **Under-age non-behavioral ads**. `AdFrequencyController` delegates to pure-Kotlin `AdPacingPolicy`: no interstitials on day one (`< 24h`) or during the first `20` lifetime age-ups, at least `4` minutes between interstitials, at most `6` per session (`SessionAdTracker`), and never during an active event, at death / within `3` age-ups after death, or within `10` minutes after a rewarded ad (with safe deferred release once blocking events finish). `AdaptiveBannerAd` sits strictly beneath the docked bottom action bar on `LifeSummaryScreen` (never overlaying documentary beats). **3 Rewarded Ad options** (all optional): **Second Wind** (Tombstone Beat 1 revive, once per session), **Reroll Event Outcome** (re-draws an event outcome once on `StoryScene` for standard lives), and **2x Daily LP Reward** (doubles Daily Life Legacy Points once per run on `DailyLifeSummaryCard`). Both interstitials and banners are suppressed when `SettingsRepository.isAdFree` is true.
- **Google Play Billing (`billing/`), In-App Review & Local Diagnostics (`feedback/`):** `BillingManager` uses `billing-ktx 8.0.0` with auto-reconnection and `onResume` purchase recovery. `PlayReviewManager` (`review-ktx 2.0.2`) enforces `ReviewEligibilityPolicy` (`sessionCount >= 2`, `characterAlive`, `!recentNegativeEvent`, `>= 90` day cooldown) on positive achievement/celebration dismiss. `FeedbackReportExporter` creates anonymized local diagnostic snapshots (`cacheDir/feedback/maisha_diagnostics.txt`) shared via `FileProvider` (`@xml/file_paths`).
- **Google Play Games v2 (`PlayGamesService`):** Cloud saves via `SnapshotsClient`, global leaderboards, and `unlockAchievement` (gracefully no-ops when `LeaderboardIds.anyConfigured()` or achievement IDs are placeholders).
- **Audio & Haptics (`AudioDirector`, `FeedbackManager` & [`docs/FEEDBACK_MAP.md`](docs/FEEDBACK_MAP.md) / [`docs/AUDIO_LICENSES.md`](docs/AUDIO_LICENSES.md)):** Lifecycle-aware `AudioDirector` plays `7` adaptive stage ambient OGG loops (`amb_infancy`, `amb_school`, `amb_city`, `amb_office`, `amb_prison`, `amb_hospital`, `amb_elder`) + `amb_mood_calm` adaptive happiness layer with `AudioFocusRequest`, ringer respect, and dialog/SFX ducking. `FeedbackManager` dispatches semantic `GameFeedbackEvent` cues via `SoundPool` (maxStreams=6, `USAGE_GAME`, `29` SFX `.ogg` assets = `37` total `.ogg` files in `res/raw/`, separate Music / Effects volume sliders) and `HapticType` (`LIGHT_TAP`, `CONFIRM`, `SUCCESS`, `WARNING`, `ERROR`) using API 29+ predefined hardware `VibrationEffect` waveforms (`EFFECT_TICK`, `EFFECT_CLICK`, `EFFECT_DOUBLE_CLICK`, `EFFECT_HEAVY_CLICK`) with pre-29 amplitude-scaled waveforms governed by **Settings > Sound > Haptic intensity** (`0f..1f`, bypassing fixed predefined waveforms below `0.85f` and silencing haptics at `0f`). Primary gameplay actions play audio; secondary taps (`SECONDARY_TAP`, `TAB_SWITCH`, `SHEET_OPEN`, `STAT_MILESTONE`) keep audio silent to avoid fatigue.
- **Notifications (`notifications/`):** WorkManager `DailyReminderWorker` + `ContextualNudgeWorker` (`UNTREATED_CONDITION` after 4h, `PENDING_LIFE_DECISION` after 6h), respecting Android 13+ `POST_NOTIFICATIONS`.

---

## 12. Maisha Standing Rules & Strict Engineering Gotchas

Always apply these standing rules on every task in this repository:

### Session & Architecture Rules
- **Read First in Every Session:** `CLAUDE.md`, `docs/GEMINI.md` (note Standing Rules reference root `GEMINI.md`; active copy lives at `docs/GEMINI.md`), `docs/GAME_OVERVIEW.md`, `docs/EVENTS_SYSTEM.md`. If docs and code disagree, **the code is the truth** — report the mismatch and update the docs.
1. **Pure Kotlin Domain Engines:** `app/src/main/java/com/maisha/game/domain/` must stay pure Kotlin: zero `android.*`, Compose, or Room imports.
2. **StateFlow-Only UI:** UI reads `StateFlow` from `@HiltViewModel` ViewModels only. Composables never mutate engine models directly.
3. **Strings & Localization:** All user-facing text goes in `app/src/main/res/values/strings.xml` (no hardcoded strings). At the end of each task, list new string keys so translations can be backfilled. **Do not** run `scripts/backfill_translations.py` unless explicitly asked.
4. **Country Neutrality:** Never default to Kenya (`"XX"` uses US-scale `0.25` neutral multiplier in `EconomyScaler` and generic flavor in `CountryCatalog`). Use `CountryCatalog`, `EconomyScaler`, and `{placeholders}`. Use `restrictedToCountry` only for genuinely local content, always with a `_world` fallback twin.
5. **Persistence Safety:** New `Character` fields need serialization-safe defaults, a Room `Migration` in `DatabaseMigrations` if they require columns, and registration in `PersistenceHardeningTest.characterFieldsGuard` and [`docs/PERSISTENCE_AUDIT.md`](docs/PERSISTENCE_AUDIT.md). Never break existing saves or omit non-destructive migrations.
6. **Event Registration Gate:** New event JSON files must be registered in both `EventRepository.loadAllFromAssets` AND `GlobalContentCoverageTest.eventAssetPaths`.

### UI & Performance Rules
7. **Semantic Color Tokens Only (`docs/DESIGN_TOKENS.md`):** Use `MaishaTheme.colors` / `MaishaKitTheme.tokens` in `@Composable` UI and keep all `Color(0x...)` literals inside `ui/theme/` (`ContrastAndTokenAuditTest` enforces zero legacy aliases and `>= 4.5:1` WCAG AA contrast in Light and Dark).
8. **No `LazyColumn` Inside `ModalBottomSheet`:** Without a bounded height, `LazyColumn` triggers fatal infinite height constraint crashes inside bottom sheets (`ActionCategorySheet`). Use `Column` + `verticalScroll(rememberScrollState())`.
9. **No Emoji in UI Chrome:** Use `AppIcons`, `MaishaIcon`, or `CountryFlag` instead of raw Unicode emoji strings.
10. **Stage & Incarceration Gating:** Respect life-stage and prison visibility rules (`SchoolPerson` lives on `education.schoolPeople`, never `Character.family`). Run `StageGatingUiTest` before and after touching tab or card visibility.
11. **Accessibility & Responsive Constraints:** Every screen must work at `360dp` width, font scale `1.3` (and Settings **Text size** up to `2.0x`), in Light and Dark themes, in RTL, with `+40%` pseudo-localisation text, and with minimum `48dp` touch targets. `StatOrb`/`StatBar` announce semantic condition bands, feed bubbles announce age + category, `DeltaChip`/`ChoiceStatChip`/`RiskChip` always pair colour with icons/arrows/text for colour-blind safety (verified under Viénot deuteranopia simulation), `LedgeCard`/`LedgeButton`/`CenterAgeUpTrigger` expose `kitSwitchFocusTarget` for Switch Access, and `Dialog`/`ModalBottomSheet` roots preserve `LocalDensity` and `LocalLayoutDirection`.
    - *Current Codebase Note:* `Theme.kt` defaults `MaishaTheme(darkTheme = false, reducedMotion = null)` with an optional `textScaleMultiplier` (`1.0f..2.0f`) applied via `LocalDensity`, while `LocalKitTokens` (`LightMaishaKitTokens` / `DarkMaishaKitTokens`), `LocalIsDarkTheme`, and `LocalReducedMotion` power semantic `Tone` tokens, Light/Dark parity, and reduced-motion support across `ui/kit/` (see [`docs/UI_KIT.md`](docs/UI_KIT.md)).
12. **Entry-Level Android 13 Performance Target (e.g. itel A665L):** Zero object allocations inside `DrawScope` hot paths, no unbounded blur (`PerformanceTier.LOW` disables Haze and `Modifier.blur` in favor of solid surfaces and modal scrims, configurable under **Settings > Appearance > Visual quality**), prefer animating `transform` (`graphicsLayer`) and `alpha`, and keep APK/AAB within [`docs/PERF.md`](docs/PERF.md) budgets.

### Process & Delivery Rules
13. **Extend Before Creating:** Read existing code first. Extend existing engines and components rather than building parallel systems. Keep diffs focused; do not touch unrelated files.
14. **Zero Stubs or Dead Controls:** No `TODO`s, stubs, lorem ipsum, or unwired buttons. Every control connects to real behavior.
15. **Mandatory Verification:** Verify every change with `.\gradlew.bat assembleDebug` and `.\gradlew.bat testDebugUnitTest`. Fix failures. Never delete or weaken a test; if behavior changed intentionally, update the test and explain why.
16. **Visual Self-Review:** For UI work, render and inspect the result (using the screenshot harness once added in Prompt 3) and fix visible flaws before finishing.
17. **Git Workflow:** After every prompt, commit and push to `https://github.com/Dr-Rank1/Life-simulator`.
18. **Privacy & Play Data Safety:** Anything adding an SDK, permission, network call, or data collection must also update `docs/PRIVACY_POLICY.md` and flag the Google Play Data Safety impact.
19. **Ambiguity Handling:** If something is ambiguous, make the smallest reasonable assumption, state it, and continue. Stop and ask only before irreversible actions (deleting features or data).
20. **Task Closeout Checklist:** Finish every task with: **files changed**, **how to verify by hand**, **new string keys**, and **known gaps**. Update `CLAUDE.md`, `docs/GEMINI.md`, and `docs/` wherever behavior changed.

---

## 13. Test Suite Overview (`app/src/test/java/com/maisha/game/`)

141 Kotlin test files (`959` tests across `169` XML suites: `958` passed, `1` pre-existing `@Ignore` in `BalanceReportGeneratorTest`) protect domain invariants, simulation balance, localization parity, serialization backwards-compatibility, content integrity, performance, Phase 3 visual/contrast/navigation quality, and UI stage gating (including `NavChromeAndPredictiveBackTest`, `JuaMascotAndStatesTest`, `DetailPassVisualsV2Test`, `PeopleAndCareerVisualsV2Test`, `HeroSceneV2Test`, `StorySceneComposerTest`, `MaishaContextAndSheetsTest`, `MaishaSurfaceAndPatternTest`, `RichnessAuditScreenshotTest`, and `ContrastAndTokenAuditTest`):
- **Core Fixtures:** `domain/TestFixtures.kt` provides `character(...)`, `person(...)`, and `gameEngine(...)` builders.
- **Content & Localization Gates:** `data/GlobalContentCoverageTest.kt` (checks >= 40 names/gender per country, flavor coverage, unique event IDs, age bounds, placeholder resolution for all 15 nations, `"XX"` neutrality), `data/FlavorInterpolatorTest.kt`, `data/CountryCatalogContentTest.kt`, `data/JobPoolTest.kt`, `data/NamePoolTest.kt`.
- **Expansion & Regression Suites:** `domain/GameExpansionFeaturesTest.kt`, `domain/EngineEdgeCaseAndSerializationTest.kt`, `domain/LegacyDeepeningTest.kt` (4-generation estate, 16 heirlooms & provenance, business lineage, country estate tax, contested wills, Family Crest evolution, Family Perks cap 3, Hall of Generations records, `generationsSustainedScore`), `domain/DailyLifeEngineTest.kt` (UTC deterministic Daily Life seeds, Life Score normalization, spoiler-free share text, streak + 1-per-week freeze, cosmetic milestones), `domain/AdPacingPolicyTest.kt` & `domain/DailyLifeAndAdControllerTest.kt` (fake-clock verification of every `AdPacingPolicy` rule + `AdFrequencyController` + daily score fairness), `data/local/PersistenceHardeningTest.kt` (v28->v34 SQLite migrations, full non-default round-trip, reflection field guard, debounced/`onStop` autosave, rolling backup restore, `.maisha` export/import, force-stop & reopen verification), `data/local/CharacterRepositoryCorruptionTest.kt`, `domain/MemorySoakTest.kt`, `domain/PerformanceBenchmarkTest.kt`.
- **UI & Robolectric Tests:** `ui/StageGatingUiTest.kt` (Compose UI assertions across toddler, student, adult dropout, retired, and incarcerated states), `ui/moments/MomentUiAndScreenshotTest.kt` (`360dp`/`fontScale 1.3` Light/Dark screenshots & interactive tutorial/accessibility checks for all 7 Moments, paired with `domain/MomentsTest.kt`), `ui/PersistenceUiTest.kt` (Restore Backup ordering, Cloud Conflict Chooser, SAF Export/Import confirmation at `360dp` / `1.3` font scale), `ui/kit/UiKitScreenshotAndBehaviorTest.kt` (Light/Dark `360dp`/`fontScale = 1.3` PNG screenshot renders, semantics/48dp targets, audited vector icon resolution, debug gallery entry), `ui/main/LifeRedesignUiAndScreenshotTest.kt` (Light/Dark `360dp`/`411dp`/`600dp`/`640dp` fixture screenshots, collapsible hero non-overlap, entry points, tab badges, jump-to-age), `ui/main/StorySceneUiAndScreenshotTest.kt` (all 8 `StoryEventCategory` Light/Dark `360dp`/`fontScale = 1.3` long-text 4-choice PNGs, typewriter/reduced-motion, in-screen Result morph, locked choice state, Back guard, `FeedbackManager` cues, and TalkBack order/risk assertions), `ui/main/ActionsRedesignUiAndScreenshotTest.kt` (Light/Dark `360dp`/`fontScale = 1.3` Actions tab & 9 migrated `SheetScaffold` board screenshots, `Suggested for you`, `Used this year`, collapsible Risk tile, Prison primary zone gating, odds-in-words confirmation sheet, `>= 48dp` targets), `ui/main/FamilyRedesignUiAndScreenshotTest.kt`, `ui/main/CareerRedesignUiAndScreenshotTest.kt` (Light/Dark `360dp`/`fontScale = 1.3` screenshots across all 6 stage fixtures — toddler, student, university, employed, retired, incarcerated — plus `AcademicDossierCard` country-neutral exam gate, `UniversityProgressOverview`, `ClubProgressAndRivalPanel`, `CareerHeroCard` + `CareerAdvisorPanel`, `WorkplaceRosterSheet` org-chart, and `JobOpportunityCard` arcade stamps), `ui/main/AssetsRedesignUiAndScreenshotTest.kt` (Light/Dark `360dp`/`fontScale = 1.3` screenshots for minor, renter, homeowner with mortgage, wealthy yacht & jet owner, bankrupt, 1/10/90-year Net Worth line charts, Allocation Donut, Cash-Flow Waterfall, Credit Score Gauge, My Place diorama tap -> `SelectedAssetDetailSheet`, Shop Affordability Meter, Mortgage Configurator Slider, and generic Country Instrument Wallet), `ui/legacy/LegacyUiAndScreenshotTest.kt` (Hall of Generations 1-gen & 6-gen screenshots in Light/Dark `360dp` `fontScale 1.3`, Tombstone Crest, Family Perks sheet), `ui/DailyAndCollectionsUiAndScreenshotTest.kt` (Slot Picker w/ Daily Life & Collections cards, `DailyLifeSummaryCard` freeze pill, 125-achievement Rarity/Progress gallery, 7-track `CollectionsScreen` Light/Dark `360dp` `fontScale 1.3` PNGs), `domain/PromotionOddsProjectionTest.kt`, `domain/ContentSafetyAuditTest.kt` (verifying all `1,432` asset events across `37` packs and dynamic engines have zero self-harm method instructions and complete `content_*` safety tags + toggle filtering), `ui/AccessibilityAndContentSafetyTest.kt` (verifying TalkBack semantics, Switch Access focus & key activation, logical `traversalIndex` order, `2.0x` text scale across core screens, RTL Arabic & `+40%` pseudo-locale captures, Viénot deuteranopia simulation captures, `StoryScene` `findahelpline.com` helpline card, and Settings `hapticIntensity`/`textScaleMultiplier`/`contentComfort` persistence), `ui/avatar/*Test.kt`, `ui/components/*Test.kt`, `ads/UnityAdsConfigTest.kt`, `feedback/FeedbackManagerTest.kt` (API 28 fallback, amplitude scaling & API 33 predefined `VibrationEffect`s, silent secondary taps, `FEEDBACK_MAP` parity), `ui/MotionAndAgeUpSequenceTest.kt` (4-timestamp `<= 900ms` Age Up sequence PNG frames, tap-to-skip, `Settings > Reduce motion` + `ANIMATOR_DURATION_SCALE = 0`, scaled sparkle vs confetti celebrations, and background/`LOW`-tier 2-layer idle cap), and the Wave 5 / Release suites (`domain/SimulationHarness.kt`, `domain/BalanceSimulationSmokeTest.kt`, `domain/BalanceReportGeneratorTest.kt`, `domain/BalanceTuningTest.kt`, `feedback/AudioDirectorTest.kt`, `data/events/EventLocalizationTokenParityTest.kt`, `ui/MultilingualScriptScreenshotTest.kt`, `ui/SimuUiAndScreenshotTest.kt`, `feedback/PlayReviewAndPrivacyTest.kt`, `ui/PlayStoreScreenshotsTest.kt`).
