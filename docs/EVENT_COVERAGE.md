# Event Content Coverage Report (`docs/EVENT_COVERAGE.md`)

> **Total Authored Events:** `664` across `19` JSON packs under `app/src/main/assets/data/events/`.
> Generated from live asset packs after Schema 2.0 linter validation (`./gradlew lintEvents`).

## 1. Summary by Age Bracket

| Age Bracket | Eligible Events (Overlap) | Country-Restricted | Global/World | Primary Density Note |
|---|---|---|---|---|
| 0-5 (Early Childhood) | 23 | 2 | 21 | Sparse — expansion candidate |
| 6-12 (Primary School) | 128 | 25 | 103 | Moderate |
| 13-17 (Teens) | 262 | 37 | 225 | Rich |
| 18-25 (Young Adult) | 484 | 46 | 438 | Rich |
| 26-45 (Prime Adult) | 512 | 38 | 474 | Rich |
| 46-59 (Middle Age) | 414 | 22 | 392 | Rich |
| 60+ (Elder) | 265 | 2 | 263 | Rich |

## 2. Age Bracket x Category Matrix

| Age Bracket | Milestone | Crime | Health | Education | Career | Finance | Relationship | Life / General |
|---|---|---|---|---|---|---|---|---|
| 0-5 (Early Childhood) | 13 | **0** | **0** | **0** | **0** | **0** | 2 | 8 |
| 6-12 (Primary School) | 16 | **0** | 2 | 37 | **0** | 27 | 31 | 15 |
| 13-17 (Teens) | 26 | 24 | 2 | 78 | 1 | 54 | 45 | 32 |
| 18-25 (Young Adult) | 30 | 41 | 3 | 45 | 58 | 166 | 99 | 42 |
| 26-45 (Prime Adult) | 34 | 40 | 7 | 7 | 74 | 191 | 120 | 39 |
| 46-59 (Middle Age) | 30 | 34 | 7 | 2 | 54 | 151 | 104 | 32 |
| 60+ (Elder) | 28 | 31 | 5 | **0** | 28 | 95 | 57 | 21 |

## 3. Summary by Category

| Category | Total Events | Share |
|---|---|---|
| Milestone | 52 | 7.8% |
| Crime | 41 | 6.2% |
| Health | 8 | 1.2% |
| Education | 91 | 13.7% |
| Career | 76 | 11.4% |
| Finance | 204 | 30.7% |
| Relationship | 130 | 19.6% |
| Life / General | 62 | 9.3% |

## 4. Summary by Country

| Scope / Country | Events | `_world` Twin Guarantee | Notes |
|---|---|---|---|
| Global (no restriction) | 560 | N/A | Available in every country |
| Neutral Twins (`*_world`) | 52 | Complete (52/52 pairs) | Country-neutral counterparts |
| `BR` | 3 | 3/3 (`100%`) | Minimum 3 met |
| `CA` | 3 | 3/3 (`100%`) | Minimum 3 met |
| `DE` | 3 | 3/3 (`100%`) | Minimum 3 met |
| `EG` | 3 | 3/3 (`100%`) | Minimum 3 met |
| `FR` | 3 | 3/3 (`100%`) | Minimum 3 met |
| `GB` | 3 | 3/3 (`100%`) | Minimum 3 met |
| `ID` | 3 | 3/3 (`100%`) | Minimum 3 met |
| `IN` | 3 | 3/3 (`100%`) | Minimum 3 met |
| `JP` | 3 | 3/3 (`100%`) | Minimum 3 met |
| `KE` | 10 | 10/10 (`100%`) | Minimum 3 met |
| `MX` | 3 | 3/3 (`100%`) | Minimum 3 met |
| `NG` | 3 | 3/3 (`100%`) | Minimum 3 met |
| `PH` | 3 | 3/3 (`100%`) | Minimum 3 met |
| `US` | 3 | 3/3 (`100%`) | Minimum 3 met |
| `ZA` | 3 | 3/3 (`100%`) | Minimum 3 met |

## 5. Coverage by Asset Pack

| Pack File | Event Count |
|---|---|
| `career_events.json` | 46 |
| `crime_events.json` | 22 |
| `education_events.json` | 35 |
| `finance_events.json` | 54 |
| `general_events.json` | 189 |
| `holiday_events.json` | 19 |
| `midlife_events.json` | 25 |
| `narrative_arcs_events.json` | 67 |
| `relationship_events.json` | 48 |
| `school_life_events.json` | 24 |
| `starter_events.json` | 29 |
| `wave3_events.json` | 15 |
| `wave4_children_events.json` | 8 |
| `wave4_crime_events.json` | 7 |
| `wave4_hobbies_events.json` | 8 |
| `wave4_love_sex_events.json` | 7 |
| `wave4_side_hustle_events.json` | 7 |
| `wave4_workplace_events.json` | 9 |
| `wildcard_twists_events.json` | 45 |

## 6. Schema 2.0 Feature Adoption

| Schema 2.0 Feature | Count |
|---|---|
| `events_with_karma_effect` | 21 |
| `events_with_requires` | 10 |
| `events_with_schedules` | 4 |
| `events_with_skill_xp` | 9 |
| `events_with_target` | 12 |
| `events_with_visible_odds` | 7 |
| `events_with_weighted_outcomes` | 7 |
| `scheduled_only_consequences` | 4 |

## 7. Visible Coverage Holes & Gaps

- **Low age-bracket density in 0-5 (Early Childhood)** (`23` overlapping events): add non-gated events specifically for this age band.
- **Low category density: `Health` in 0-5 (Early Childhood)** (`0` events).
- **Low category density: `Education` in 0-5 (Early Childhood)** (`0` events).
- **Low category density: `Relationship` in 0-5 (Early Childhood)** (`2` events).
- **Low category density: `Crime` in 6-12 (Primary School)** (`0` events).
- **Low category density: `Health` in 6-12 (Primary School)** (`2` events).
- **Low category density: `Career` in 6-12 (Primary School)** (`0` events).
- **Low category density: `Health` in 13-17 (Teens)** (`2` events).
- **Low category density: `Career` in 13-17 (Teens)** (`1` events).
- **Low category density: `Health` in 18-25 (Young Adult)** (`3` events).
- **Low category density: `Education` in 46-59 (Middle Age)** (`2` events).
- **Low category density: `Education` in 60+ (Elder)** (`0` events).
- **Low country-local count for `BR`** (`3` local events — consider broadening career/midlife local events beyond teens/general).
- **Low country-local count for `CA`** (`3` local events — consider broadening career/midlife local events beyond teens/general).
- **Low country-local count for `DE`** (`3` local events — consider broadening career/midlife local events beyond teens/general).
- **Low country-local count for `EG`** (`3` local events — consider broadening career/midlife local events beyond teens/general).
- **Low country-local count for `FR`** (`3` local events — consider broadening career/midlife local events beyond teens/general).
- **Low country-local count for `GB`** (`3` local events — consider broadening career/midlife local events beyond teens/general).
- **Low country-local count for `ID`** (`3` local events — consider broadening career/midlife local events beyond teens/general).
- **Low country-local count for `IN`** (`3` local events — consider broadening career/midlife local events beyond teens/general).
- **Low country-local count for `JP`** (`3` local events — consider broadening career/midlife local events beyond teens/general).
- **Low country-local count for `MX`** (`3` local events — consider broadening career/midlife local events beyond teens/general).
- **Low country-local count for `NG`** (`3` local events — consider broadening career/midlife local events beyond teens/general).
- **Low country-local count for `PH`** (`3` local events — consider broadening career/midlife local events beyond teens/general).
- **Low country-local count for `US`** (`3` local events — consider broadening career/midlife local events beyond teens/general).
- **Low country-local count for `ZA`** (`3` local events — consider broadening career/midlife local events beyond teens/general).
- **Overall `Health` event pool** (`8` events, `1.2%`) is thin relative to Finance/Relationship.
