# Maisha Reusable UI Component Kit (`com.maisha.game.ui.kit`)

> **Scope:** Reusable, theme-aware, accessible Compose primitives shared across redesigned screens (`Prompts 6–15`).  
> **Token & Theme Backing:** [`MaishaTokens.kt`](../app/src/main/java/com/maisha/game/ui/theme/MaishaTokens.kt) & [`Theme.kt`](../app/src/main/java/com/maisha/game/ui/theme/Theme.kt) (`Tone`, `LightMaishaKitTokens`, `DarkMaishaKitTokens`, `LocalReducedMotion`).

---

## 1. Design Contract & Accessibility Rules

1. **Semantic `Tone` Parameters Only:** Components accept a semantic `Tone` enum (`NEUTRAL`, `BRAND`, `POSITIVE`, `WARNING`, `DANGER`, `INFO`, `MUTED`, `WARM`), never raw `Color` arguments.
2. **Light & Dark Theme Parity:** Wrapping screens in `MaishaTheme(darkTheme = ...)` automatically switches `LocalKitTokens` between Warm Ivory Daylight and Warm Espresso Dusk palettes.
3. **48dp Minimum Touch Targets:** Every interactive control (`LedgeButton` across all sizes, clickable `LedgeCard`, `ListRow`, `SectionHeader` action, interactive `TagChip`, `SheetScaffold` close button, `InlineBanner` action & dismiss buttons) enforces `>= 48.dp` touch target bounds.
4. **Screen Reader Semantics:** Every component attaches explicit `semantics` / `contentDescription`, `heading()` on titles, `Role.Button`, and `stateDescription` where applicable.
5. **Idle Silence & Reduced Motion:** Components contain zero idle infinite animations; motion occurs strictly on transient presses or state value changes and snaps immediately when `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` (`LocalReducedMotion.current`). `Skeleton` only shimmers when `animated = true` and reduced-motion is off.
6. **Pure Vector Icons:** All illustrations and category icons use vector paths in [`AppIcons.kt`](../app/src/main/java/com/maisha/game/ui/theme/AppIcons.kt) and [`MaishaIcon.kt`](../app/src/main/java/com/maisha/game/ui/components/MaishaIcon.kt); no emoji in UI chrome.

---

## 2. Theme & Tokens

```kotlin
MaishaTheme(
    darkTheme = isSystemInDarkTheme(),
    performanceTier = performanceTier,
    reducedMotion = null // auto-reads Settings.Global.ANIMATOR_DURATION_SCALE
) {
    val tokens = MaishaKitTheme.tokens
    // All ui/kit composables resolve tokens automatically.
}
```

---

## 3. Component Reference & Usage Snippets

### `LedgeCard` (`ui/kit/LedgeCard.kt`)

Four surface hierarchy variants (`FLAT`, `RAISED`, `TINTED`, `SUNKEN`) with an optional 3D tactile bottom ledge (`hasLedge`) and spring squash + haptic feedback when `onClick != null`.

```kotlin
LedgeCard(
    variant = LedgeCardVariant.RAISED,
    tone = Tone.POSITIVE,
    hasLedge = true,
    onClick = { onOpenDetails() }
) {
    Text("Quarterly Dividend Ready", style = MaterialTheme.typography.titleSmall)
    Text("Tap to inspect payouts", style = MaterialTheme.typography.bodySmall)
}
```

### `LedgeButton` (`ui/kit/LedgeButton.kt`)

Physical 3D button reusing the `AgeUpButton` spring squash physics (`Spring.DampingRatioMediumBouncy`, `Spring.StiffnessMedium`). Supports `PRIMARY`, `SECONDARY`, `DANGER`, `GHOST` variants and `SMALL` (`48.dp`), `MEDIUM` (`52.dp`), `LARGE` (`58.dp`) sizes, plus `loading` and `enabled`.

```kotlin
LedgeButton(
    text = "Confirm Upgrade",
    onClick = onConfirm,
    variant = LedgeButtonVariant.PRIMARY,
    size = LedgeButtonSize.LARGE,
    leadingIcon = AppIcons.Sunrise,
    fillMaxWidth = true,
    loading = uiState.isSubmitting
)
```

### `SheetScaffold` (`ui/kit/SheetScaffold.kt`)

Standard `ModalBottomSheet` shell featuring a warm drag handle, sticky header with a 48dp close button, optional sticky `bottomBar`, IME + navigation bar padding, and a `Column + verticalScroll` body (never `LazyColumn`).

```kotlin
SheetScaffold(
    title = "Clinic Care",
    subtitle = "Select a treatment tier",
    leadingIcon = AppIcons.HealthHospital,
    tone = Tone.POSITIVE,
    onDismiss = { showSheet = false },
    bottomBar = {
        LedgeButton(
            text = "Close",
            onClick = { showSheet = false },
            variant = LedgeButtonVariant.SECONDARY,
            fillMaxWidth = true
        )
    }
) {
    ListRow(
        title = "Public Clinic",
        subtitle = "Zero-fee checkup with baseline recovery",
        icon = AppIcons.HealthClinic,
        tone = Tone.INFO,
        onClick = onPickPublicClinic
    )
}
```

### `StatOrb`, `StatOrbRow`, `MiniStatOrb`, & `StatBar` (`ui/kit/StatMetrics.kt`)

Ring (`StatOrb`, `MiniStatOrb`) and linear (`StatBar`) gauges using bold `Fredoka` tabular numerals (`"tnum"`), threshold semantic coloring (`>= 70 -> POSITIVE`, `40..69 -> WARNING`, `< 40 -> DANGER`; inverted with `invertPolarity = true`), animated delta pips when values change, and an optional `floatingDeltaOverlay` slot for anchoring `FloatingStatDeltaPill` overlays directly to hero/top-bar orbs.

```kotlin
StatOrbRow(
    items = persistentListOf(
        StatOrbData("health", "Health", stats.health, Icons.Rounded.Favorite, delta = 4),
        StatOrbData("happy", "Happy", stats.happiness, Icons.Rounded.WbSunny, delta = -2),
        StatOrbData("smarts", "Smarts", stats.smarts, Icons.Rounded.Psychology),
        StatOrbData("stress", "Stress", stress, AppIcons.UnderworldHeat, invertPolarity = true)
    )
)

StatBar(
    label = "Portfolio Goal",
    value = 72,
    icon = AppIcons.MarketsChart,
    delta = 6
)
```

### Semantic Chips (`ui/kit/Chips.kt`)

Built on a shared single pill anatomy tinted by semantic `Tone`:

```kotlin
RiskChip(riskLevel = ActivityRiskLevel.MODERATE)
AgeLockChip(requiredAge = 18, unlocked = character.age >= 18)
PriceChip(formattedPrice = "$1,250", affordable = character.stats.money >= 1250)
DeltaChip(delta = +12)
StatusPill(label = "Verified", tone = Tone.INFO, leadingIcon = AppIcons.LicenseBadge)
TagChip(
    label = "Markets",
    tone = Tone.BRAND,
    selected = filter == Filter.MARKETS,
    onClick = { filter = Filter.MARKETS }
)
```

### Layout Patterns & Loading (`ui/kit/Patterns.kt`, `ui/kit/InlineBannerAndSkeleton.kt`)

```kotlin
SectionHeader(
    title = "Wealth & Property",
    subtitle = "Owned assets and active markets",
    icon = AppIcons.Wealth,
    actionLabel = "View All",
    onActionClick = onOpenAssets
)

ListRow(
    title = "Start a Business",
    subtitle = "Launch a local venture",
    icon = AppIcons.BusinessBuilding,
    tone = Tone.BRAND,
    trailingContent = { PriceChip("$5,000", affordable = true) },
    onClick = onStartBusiness
)

EmptyState(
    title = "No Holdings Yet",
    body = "Open a savings account or purchase property when eligible.",
    icon = AppIcons.Sunrise,
    tone = Tone.WARM,
    ctaLabel = "Browse Market",
    onCtaClick = onBrowse
)

LockedState(
    title = "Commercial Flight License",
    unlockRequirement = "Age 21+ & 4-Year University Degree",
    progress = 0.75f,
    progressLabel = "18 / 21",
    tone = Tone.WARNING
)

InlineBanner(
    severity = BannerSeverity.WARNING,
    message = "Inflation surged this year; upkeep costs rose.",
    actionLabel = "Review Budget",
    onActionClick = onReviewBudget,
    onDismiss = onDismissBanner
)

SkeletonCard(animated = !uiState.reducedMotion)
```

---

## 4. Audited Category Icons (`AppIcons` & `MaishaIcon`)

Vectors added to [`AppIcons.kt`](../app/src/main/java/com/maisha/game/ui/theme/AppIcons.kt) with semantic lookups via `forActionCategory`, `forCareerCategory`, and `forAssetCategory` (plus wrappers `MaishaActionCategoryIcon`, `MaishaCareerCategoryIcon`, `MaishaAssetCategoryIcon` in [`MaishaIcon.kt`](../app/src/main/java/com/maisha/game/ui/components/MaishaIcon.kt)):

- **Brand / Dawn:** `Sunrise`
- **Actions (`ActionCategoryIcon`):** `Childhood`, `MindBody`, `SideHustle`, `SkillCraft`, `AdoptionPets`, `RelocationCompass`, `DrivingWheel`, `Philanthropy`, `BucketGoal`
- **Career (`CareerCategoryIcon`):** `BusinessBuilding`, `SchoolClub`, `TradeSkill`, `LicenseBadge`, `MilitaryShield` (+ `Sunrise` for Retirement)
- **Assets (`AssetCategoryIcon`):** `RealEstate`, `VehicleCar`, `Watercraft`, `MarketsChart`, `BankVault`, `CreditCard`, `Remittance`, `WillDocument`, `HeirloomGem`

---

## 5. Debug Gallery, Previews & Screenshots

- **Debug Gallery Route:** In debug builds (`BuildConfig.DEBUG`), open **Settings > Developer > Open UI Kit Gallery** ([`KitGalleryScreen.kt`](../app/src/main/java/com/maisha/game/ui/kit/KitGalleryScreen.kt)) to inspect every component with live Light/Dark, Reduced-Motion, Loading, and Sheet toggles. Excluded cleanly from release builds.
- **Compose Previews:** [`KitPreviews.kt`](../app/src/main/java/com/maisha/game/ui/kit/KitPreviews.kt) (`widthDp = 360`, `fontScale = 1.3f`, Light + Dark).
- **Automated Screenshot & Accessibility Suite:** [`UiKitScreenshotAndBehaviorTest.kt`](../app/src/test/java/com/maisha/game/ui/kit/UiKitScreenshotAndBehaviorTest.kt) verifies Light & Dark rendering at `360dp` (`fontScale = 1.3`), `>= 48dp` touch targets, `contentDescription` / semantics, reduced-motion snap behavior, audited icon vectors, and saves PNG captures into `app/build/screenshots/kit/`.
- **Migrated Action Hubs (`SheetScaffold` + `LedgeCard`):** [`ActionsScreen.kt`](../app/src/main/java/com/maisha/game/ui/main/ActionsScreen.kt), [`ActionCard.kt`](../app/src/main/java/com/maisha/game/ui/components/ActionCard.kt), [`ActionZonesAndConfirm.kt`](../app/src/main/java/com/maisha/game/ui/components/ActionZonesAndConfirm.kt), and all 9 action boards (`HealthWellnessHub`, `LeisureLifestyleBoard`, `SkillsMasterySheet`, `SideHustlesSheet`, `CrimeHeistBoard`, `PrisonYardBoard`, `DoubleLifeSheet`, `RelocationBoard`, `PhilanthropyGoalsSheet`) are migrated onto `ui/kit/` with screenshots captured by [`ActionsRedesignUiAndScreenshotTest.kt`](../app/src/test/java/com/maisha/game/ui/main/ActionsRedesignUiAndScreenshotTest.kt) in `app/build/screenshots/actions_redesign/`.
- **Migrated Family, Canvas Tree, Person Profile & Dating Stack (`SheetScaffold` + `LedgeCard`):** [`FamilyScreen.kt`](../app/src/main/java/com/maisha/game/ui/main/FamilyScreen.kt), [`FamilyTreeCanvas.kt`](../app/src/main/java/com/maisha/game/ui/components/FamilyTreeCanvas.kt), [`PersonDetailSheet.kt`](../app/src/main/java/com/maisha/game/ui/components/PersonDetailSheet.kt), [`DatingMatchSheet.kt`](../app/src/main/java/com/maisha/game/ui/components/DatingMatchSheet.kt), [`PersonCard.kt`](../app/src/main/java/com/maisha/game/ui/components/PersonCard.kt), [`PetCard.kt`](../app/src/main/java/com/maisha/game/ui/components/PetCard.kt), and [`PetDetailSheet.kt`](../app/src/main/java/com/maisha/game/ui/components/PetDetailSheet.kt) render on `MaishaKitTheme.tokens` (`SheetScaffoldContent` now supplies an explicit `tokens.surface` backing), with Light/Dark screenshots and a 30-node `PerformanceTier.LOW` Canvas pan check captured by [`FamilyRedesignUiAndScreenshotTest.kt`](../app/src/test/java/com/maisha/game/ui/main/FamilyRedesignUiAndScreenshotTest.kt) in `app/build/screenshots/family_redesign/`.
- **Migrated Career, Education Path, Org-Chart & Pension Dashboard (`LedgeCard` + `SheetScaffold` + `drawWithCache`):** [`CareerScreen.kt`](../app/src/main/java/com/maisha/game/ui/main/CareerScreen.kt), [`CareerProgressVisuals.kt`](../app/src/main/java/com/maisha/game/ui/components/CareerProgressVisuals.kt), [`CareerStagePanels.kt`](../app/src/main/java/com/maisha/game/ui/components/CareerStagePanels.kt), [`AcademicDossierCard.kt`](../app/src/main/java/com/maisha/game/ui/components/AcademicDossierCard.kt), [`CareerHeroCard.kt`](../app/src/main/java/com/maisha/game/ui/components/CareerHeroCard.kt), [`JobOpportunityCard.kt`](../app/src/main/java/com/maisha/game/ui/components/JobOpportunityCard.kt), and [`WorkplaceRosterSheet.kt`](../app/src/main/java/com/maisha/game/ui/components/WorkplaceRosterSheet.kt) render School/University paths & ring gauges, Club rank tracks/letter jackets/rival cards, 6-rank Corporate Road, Salary Sparkline, `"What should I do this year?"` advisor chips, Arcade Stamp job listings, Supervisor->You->Coworkers org chart, and Retired Pension Dashboard with Light/Dark screenshots captured by [`CareerRedesignUiAndScreenshotTest.kt`](../app/src/test/java/com/maisha/game/ui/main/CareerRedesignUiAndScreenshotTest.kt) in `app/build/screenshots/career_redesign/`.
- **Migrated Assets Wealth Dashboard, My Place Diorama & Financial Charts (`LedgeCard` + `SheetScaffold` + `drawWithCache`):** [`AssetsScreen.kt`](../app/src/main/java/com/maisha/game/ui/main/AssetsScreen.kt), [`AssetsChartsAndDiorama.kt`](../app/src/main/java/com/maisha/game/ui/components/AssetsChartsAndDiorama.kt), [`MortgageConfiguratorSheet.kt`](../app/src/main/java/com/maisha/game/ui/components/MortgageConfiguratorSheet.kt), [`AssetsDetailSheets.kt`](../app/src/main/java/com/maisha/game/ui/main/AssetsDetailSheets.kt), and [`CountryFinanceSheet.kt`](../app/src/main/java/com/maisha/game/ui/components/CountryFinanceSheet.kt) deliver `MyPlaceDioramaCard`, `NetWorthHistoryChartCard` (1/10/90yr `YearSnapshot` trajectories), `AllocationDonutCard`, `CashFlowWaterfallCard`, `CreditScoreGaugeCard` (300–850), generic `CountryInstrumentWalletCard`, shop affordability meters, and interactive Mortgage Configurator sliders with Light/Dark 360dp `fontScale = 1.3` screenshots captured by [`AssetsRedesignUiAndScreenshotTest.kt`](../app/src/test/java/com/maisha/game/ui/main/AssetsRedesignUiAndScreenshotTest.kt) in `app/build/screenshots/assets_redesign/`.

---

## 6. Phase 3 Material, Context, Illustration, Mascot & Navigation Chrome System (`Prompts 28–43`)

1. **Material System (`MaishaSurfaces.kt`):** Six surface recipes (`PAPER`, `ENAMEL`, `GLASS`, `METAL`, `STONE`, `CLOTH`) via `Modifier.surface(...)` / `Modifier.maishaSurface(...)` using OKLab tonal ramps, `1dp` inner top highlights, layered key+ambient shadows, and `SurfaceAssetCache` (12 cached 24dp `ShaderBrush` vector tile patterns via `Modifier.maishaPattern(...)`). Automatically simplifies to single-pass solid surfaces on `PerformanceTier.LOW` (`LocalPerformanceTier.current == PerformanceTier.LOW`).
2. **14 Domain Contexts (`MaishaContext.kt`) & `ContextHeaderBanner` (`ui/kit/ContextHeaderBanner.kt`):** `HEALTH`, `CAREER`, `FINANCE`, `ROMANCE`, `CRIME`, `PRISON`, `EDUCATION`, `LEISURE`, `POLITICS`, `BUSINESS`, `FAME`, `FAMILY`, `RELOCATION`, and `LEGACY` theme all `SheetScaffold` sheets, Settings, Achievements, and Collections with 3-layer scroll-driven parallax Canvas backdrops, directional contrast scrims (`>= 4.5:1`), `LocalMaishaContext` card harmonization, and predictive back + detent haptic ticks (`HapticType.LIGHT_TAP`) on `SheetScaffold` (`shouldDismissOnBackPress = false` delegating to `PredictiveBackHandler`).
3. **Procedural Canvas Illustration Library (`ui/illustrations/`, `DetailPassVisuals.kt`, `PeopleAndCareerVisuals.kt`, `HeroScene`):**
   - `StorySceneComposer.kt`, `StorySceneIndoorArtwork.kt`, `StorySceneOutdoorArtwork.kt`: 30 distinct indoor/outdoor settings with weather, season, country accents, 25 props, and result zoom (`LOW` static fallback).
   - `AssetVectorLibrary.kt`, `AssetPropertyArtwork.kt`, `AssetVehicleArtwork.kt`: 40+ procedural properties/vehicles/watercraft/aircraft rendered at 56/120/220dp LoD with condition shine/wear.
   - `DetailPassVisuals.kt`: Procedural tombstone stone grain + cracks + progressive `yearsSinceDeath` moss + dusk sky + vigil candle, `EngravedStoneText` (`FontFamily.Serif` with `clearAndSetSemantics {}` on secondary bevel text), hospital wristband + baby blanket birth card, `PolaroidSlotFrame` (sepia desaturated photo + black ribbon for deceased slots), and `CrestGenerationBadge`.
   - `PeopleAndCareerVisuals.kt` & `FamilyTreeCanvas.kt`: 6-generation curved Bezier vine trees with minimap, `DualRingBondAvatarFrame`, `DramaFlameGauge`, `StickerPersonalityTag`, `CareerSixRankRoad` + `SchoolStagePath`, and `DeskPropBadge` / `ClubShieldBadge` org/club badges.
4. **Sunbird Mascot `Jua` & Designed States (`JuaMascot.kt`, `DesignedEmptyAndErrorStates.kt`, `AppLoadingIndicator.kt`):**
   - `JuaMascot` renders a pure-Canvas emerald/gold sunbird across 6 poses (`IDLE`, `WAVE`, `CELEBRATE`, `THINK`, `WORRIED`, `POINT`) rigged via lightweight `graphicsLayer` motion (strictly static on `PerformanceTier.LOW` and `LocalReducedMotion`).
   - **Editorial Gating Rule:** Jua is displayed on coach marks, empty/error states, non-blocking offline notices (`InlineOfflineFlavorNotice`), streaks, and `AdFreeThankYouBanner`, and is **strictly suppressed** during `HEALTH`/`CRIME`/sad/death events and `INCARCERATED_LOCKED` scenes (`INCARCERATED_LOCKED.juaPose == null`).
   - `DesignedStateScene` supplies 20 domain-accented states; `AppLoadingIndicator` shimmer skeletons and `MaishaButtonPulseDots` replace every bare `CircularProgressIndicator` (`0` remaining in `src/main`).
5. **Polished Navigation Chrome & Predictive Back (`BottomNav.kt`, `LeftNavRail.kt`, `LifeTopBar`, `NavAnimations.kt`):**
   - `ActionDockWithCenterAge`: Sliding spring indicator pill bound to `DockActionTab` heights (`boundsInParent()`), `MorphingNavTabIcon` (crisp stroke outline morphing into filled duotone icon with spring bounce), `DockActionBadge` pop-in ring burst, and segmented **`PathMeasure` Year Ring** around `CenterAgeUpTrigger` synced to `yearQuestProgress`, `Person.interactedTypesThisYear`, and yearly activity flags (`computeYearRingProgress`).
   - `LifeTopBar`: `MaishaSurface.GLASS` with cached diagonal gloss highlight (`LOW` solid fallback), scroll-faded elevation, non-overlapping `Age` / `MiniStatOrb` transition, and 4-point Canvas coin sparkles on positive cash gains.
   - `AndroidManifest.xml` (`android:enableOnBackInvokedCallback="true"`), `NavAnimations.rememberPredictiveBackModifier`, `MaishaNavHost` predictive pop transitions (`predictivePopEnter`/`predictivePopExit`), `OnboardingScreen`, and `SheetScaffold`. See [`RICHNESS_BEFORE_AFTER.md`](RICHNESS_BEFORE_AFTER.md).
