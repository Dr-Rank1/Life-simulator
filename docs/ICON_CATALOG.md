# Maisha Icon & Medallion Catalog (`docs/ICON_CATALOG.md`)

> **Grid & Stroke Spec:** `24dp x 24dp` viewport (`24f x 24f`), consistent `1.9f` stroke width, `StrokeCap.Round`, `StrokeJoin.Round`.
> **Duotone Spec:** Closed-contour interior fill (`fillAlpha = 0.22f`), unified `1.9f` primary stroke (`strokeAlpha = 1.0f`), and a specular highlight dot (`fillAlpha = 0.45f` + `Medallion` highlight halo). Zero raw Unicode emoji allowed in UI Chrome (`IconCatalogAndMedallionTest` fails the build on any emoji literal or missing `AppIcons.*` reference).

---

## 1. Reusable `Medallion` Component (`ui/kit/Medallion.kt`)

| Property | Values | Notes |
|---|---|---|
| **Shapes (`MedallionShape`)** | `CIRCLE`, `ROUNDED_SQUARE` | Rounded-square corner radius scales (`9/12/16/20dp`) per size |
| **Sizes (`MedallionSize`)** | `SM` (`32dp` / `16dp` icon), `MD` (`40dp` / `20dp`), `LG` (`56dp` / `28dp`), `XL` (`72dp` / `36dp`) | Clickable medallions enforce `>= 48dp` TalkBack/Switch touch target |
| **States (`MedallionState`)** | `NORMAL`, `LOCKED` (muted `STONE` plate @ 65% opacity + `Lock` corner badge), `NEW` (top-end sunrise sparkle badge), `SELECTED` (`2.5dp` outer tone ring + enamel plate) | Exposes `stateDescription` (`Locked` / `New` / `Selected`) and `disabled()` semantics |

---

## 2. Domain Resolvers in `AppIcons` (`ui/theme/AppIcons.kt`)

| Domain Enum | Resolver Function | Total Icons |
|---|---|---:|
| `ActionCategoryIcon` | `AppIcons.forActionCategory(category)` | 14 |
| `CareerCategoryIcon` | `AppIcons.forCareerCategory(category)` | 14 |
| `AssetCategoryIcon` | `AppIcons.forAssetCategory(category)` | 13 |
| `SkillType` (`Guitar`, `Cooking`, `MartialArts`, `Programming`, `Writing`) | `AppIcons.forSkill(skill)` | 5 |
| `SchoolClub` (`Debate`, `Football`, `Drama`, `Coding`, `Music`) | `AppIcons.forSchoolClub(club)` | 5 |
| `CareerTrack` (`Entertainment`, `ProSports`, `Medical`, `Legal`, `Software`, `Corporate`) | `AppIcons.forCareerTrack(track)` | 7 |
| `AssetType` (`House`, `Car`, `Motorbike`, `Boat`, `PrivateJet`, `Land`, `Heirloom`) | `AppIcons.forAssetType(assetType)` | 7 |
| `RelationType` (`Mother`, `Father`, `Sibling`, `Spouse`, `Child`, `Grandchild`, `Friend`, `BestFriend`, `Enemy`) | `AppIcons.forRelation(relation)` | 9 |
| `StatType` | `AppIcons.forStat(type)` | 13 |
| `AchievementCategory` | `AppIcons.forAchievementCategory(category)` | 7 |
| `MainTab` | `AppIcons.forMainTab(tab)` | 5 |
| `CrimeType` / `InteractionType` | `AppIcons.forCrime` / `AppIcons.forInteraction` | 3 + 21 |
| `Settings` & `Meta` (`SettingsSound`, `SettingsAppearance`, `SettingsPrivacy`, `SettingsLanguage`, `SettingsFeedback`, `SettingsBackup`, etc.) | Registered in `AppIcons.catalog` | 18 |

**Audited Total (`AppIcons.catalog`):** `115` named `ImageVector` entries (`>= 90` Prompt 35 gate), generated purely via Kotlin `ImageVector.Builder` DSL with zero raster icon assets, plus 5 outline-to-filled duotone `MorphingNavTabIcon` vectors in `BottomNav.kt`.

---

## 3. Rules When Adding or Touching Icons

1. Define every new icon inside `AppIcons` using `duotoneIcon(...)` (or `strokeIcon(...)` for open polylines) on the `24dp` grid with `strokeLineWidth = 1.9f`, `StrokeCap.Round`, `StrokeJoin.Round`.
2. Register the new `MaishaIconSpec` in `AppIcons.catalog`.
3. Never hardcode Unicode emoji characters inside `app/src/main/java/com/maisha/game/ui/`; use `AppIcons`, `MaishaIcon`, `Medallion`, or `CountryFlag`.
4. Verify with `.\gradlew.bat :app:testDebugUnitTest --tests "com.maisha.game.ui.theme.IconCatalogAndMedallionTest"`.
