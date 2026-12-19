# Maisha Event Coverage Matrix (`docs/EVENT_COVERAGE.md`)

> Updated after **Prompt 59 (Career 2.0 Event Expansion)**: added **`150` unique career events (`+ 15 _world` universal twins)** in `career_depth_events.json` and **`8` 3-step career arcs (`24` events)** in `career_arcs_events.json` on top of Wave 5 + Career Mode packs (`career_modes_part1_events.json`, `career_modes_part2_events.json`, `career_country_events.json`).
> All `lintEvents` (`EventContentLintTest`, `ContentSafetyAuditTest`) and `GlobalContentCoverageTest` checks pass with **0 violations**.

## Career 2.0 Coverage Expansion (Prompt 59)

| Bucket | Count | Target Gate Tags | File |
|---|---:|---|---|
| Industry & Career Path events | 40 | `requires_industry_<16 industries>`, `requires_career_path_<id>` | `career_depth_events.json` |
| Employer Size & Culture events | 30 | `requires_employer_startup` (8), `requires_employer_bureaucracy` (8), `requires_employer_family` (7), `requires_employer_multinational` (7) | `career_depth_events.json` |
| Role Level & Management Track | 25 | `requires_management` (10), `requires_senior_level` (10), `requires_exec_level` (5) | `career_depth_events.json` |
| Job Loss, Gaps & Comebacks | 20 | `requires_unemployed` (bridge gigs, returnships, CV gap framing) | `career_depth_events.json` |
| Late Career & Pre-Retirement (`50+`) | 20 | `requires_late_career` (phased work, reverse-mentoring, succession) | `career_depth_events.json` |
| Country Work Profile (`+ _world` twins) | 15 (+15) | `restrictedToCountry` across all 15 countries + `_world` universal twins | `career_depth_events.json` |
| 8 Multi-Step Career Arcs (3 steps each) | 24 | Promotion Rivalry, Mentor Succession, Risky Project, Whistleblower, Acquisition, Second Act After Layoff, Family Enterprise Inheritance, Relocation Abroad | `career_arcs_events.json` |

### Authenticity Notes for Native Review (Prompt 59 Career Additions)
- **Kenya (`KE`), Nigeria (`NG`), South Africa (`ZA`), Egypt (`EG`):** Cover workplace SACCO co-guarantee bylaws (`KE`), NYSC PPA onboarding norms (`NG`), accredited Workplace Skills Levy learnerships (`ZA`), and licensed Ministry-stamped Gulf relocation contracts (`EG`).
- **India (`IN`), Philippines (`PH`), Indonesia (`ID`):** Highlight ESOP pre-IPO perquisite taxation (`IN`), graveyard BPO client shift circadian recovery (`PH`), and Lebaran *mudik* + statutory 13th-month THR budgeting (`ID`).
- **Brazil (`BR`), Mexico (`MX`), US, Canada (`CA`), UK (`GB`), France (`FR`), Germany (`DE`), Japan (`JP`):** Address CLT vs PJ contractor net trade-offs (`BR`), May *PTU profit-sharing* (`MX`), HSA + 401(k) employer matching (`US`), winter flex-weeks (`CA`), IR35 contractor determination (`GB`), 35h compensatory *RTT* leave (`FR`), Works Council + *Bildungsurlaub* training days (`DE`), and *Shunto* spring wage talks vs *shukkin*/late hours (`JP`).
- **3-Step Narrative Arcs (`career_arcs_events.json`):** Written so whistleblower events test safety calibration governance without graphic violence or legal-action triggers, keeping career dilemma depth approachable across standard content comfort settings.

## 1. Age Band × Category Matrix (Excluding `scheduled_only`)

| Age Band | `general` | `health` | `education` | `career` / `job` | `finance` | `relationship` | `crime` | `holiday` | `family` | `politics` |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| `0–5` | 13 | 17 | 10 | 0 | 4 | 0 | 0 | 13 | 28 | 0 |
| `6–12` | 71 | 47 | 84 | 16 | 29 | 3 | 9 | 31 | 75 | 0 |
| `13–17` | 109 | 39 | 133 | 63 | 42 | 20 | 18 | 26 | 48 | 5 |
| `18–25` | 191 | 107 | 101 | 192 | 218 | 81 | 35 | 42 | 83 | 29 |
| `26–45` | 169 | 81 | 15 | 150 | 186 | 92 | 27 | 40 | 80 | 52 |
| `46–59` | 138 | 78 | 38 | 59 | 121 | 81 | 20 | 34 | 86 | 33 |
| `60–120` | 86 | 79 | 36 | 30 | 108 | 54 | 17 | 34 | 69 | 36 |

### Prior Coverage Holes Closed in Wave 5
- `0–5` Health (`0 -> 17`), Education (`0 -> 10`), Family (`0 -> 28`)
- `6–12` Health (`2 -> 47`), Crime (`0 -> 9`), Career/Gigs (`0 -> 16`), Finance (`0 -> 29`)
- `13–17` Health (`2 -> 39`), Career (`1 -> 63`), Finance (`1 -> 42`), Politics (`0 -> 5`)
- `18–25` Health (`3 -> 107`), Politics (`0 -> 29`)
- `46–59` Education (`2 -> 38`), Health (`6 -> 78`)
- `60+` Education (`0 -> 36`), Health (`4 -> 79`)

## 2. Country Pack Distribution (After Wave 5)

Each of the 15 countries received `+20` local (`restrictedToCountry`) events distributed `0–12: 4`, `13–22: 5`, `23–45: 6`, `46+: 5`, including a complete 3-step `requires_event` story arc, paired with `+20` `_world` universal twins (`40` events per country file):

| Country | Local Events | World Twins (`_world`) | Pack File |
|---|---:|---:|---|
| `KE` (Kenya) | 30 | 30 | `wave5_ke_events.json` (+ legacy packs) |
| `NG` (Nigeria) | 23 | 23 | `wave5_ng_events.json` (+ `general_events.json`) |
| `ZA` (South Africa) | 23 | 23 | `wave5_za_events.json` (+ `general_events.json`) |
| `EG` (Egypt) | 23 | 23 | `wave5_eg_events.json` (+ `general_events.json`) |
| `IN` (India) | 23 | 23 | `wave5_in_events.json` (+ `general_events.json`) |
| `PH` (Philippines) | 23 | 23 | `wave5_ph_events.json` (+ `general_events.json`) |
| `ID` (Indonesia) | 23 | 23 | `wave5_id_events.json` (+ `general_events.json`) |
| `BR` (Brazil) | 23 | 23 | `wave5_br_events.json` (+ `general_events.json`) |
| `MX` (Mexico) | 23 | 23 | `wave5_mx_events.json` (+ `general_events.json`) |
| `US` (United States) | 23 | 23 | `wave5_us_events.json` (+ `general_events.json`) |
| `CA` (Canada) | 23 | 23 | `wave5_ca_events.json` (+ `general_events.json`) |
| `GB` (United Kingdom) | 23 | 23 | `wave5_gb_events.json` (+ `general_events.json`) |
| `FR` (France) | 23 | 23 | `wave5_fr_events.json` (+ `general_events.json`) |
| `DE` (Germany) | 23 | 23 | `wave5_de_events.json` (+ `general_events.json`) |
| `JP` (Japan) | 23 | 23 | `wave5_jp_events.json` (+ `general_events.json`) |

## 3. Native-Reader Authenticity Notes (For Review Before Release)
- **`KE`:** References county clinics, chama, SACCO, mitumba bales, murram paths, Mombasa Road/Nairobi youth hubs, upcountry shamba/borehole obligations, SGR rail, and NHIF medical transitions. Verify post-NHIF/SHA naming preference with a Kenyan reviewer.
- **`NG`:** References Surulere/Ikeja/Yaba hubs, ASUU-style term delays without naming unions, firstborn family obligations, solar-vs-generator compound trade-offs, agent tenancy fees, owambe budgets, and abroad/diaspora trade. Check regional Lagos vs non-Lagos relatability.
- **`ZA`:** References spaza counters, TVET vs NSFAS aid queues, taxi-rank commutes, Highveld winter sports, Heritage Day (`potjiekos`), stokvel land pooling, shisanyama permits, load-shedding solar crafts, and customary lobola moderation. Confirm Gauteng vs Western Cape neutrality.
- **`EG`:** References Zamalek river kites, Azbakeya bookstalls, private `Thanaweya Amma` lesson costs, shared microbus fare etiquette, Gulf contract broker diligence, Alexandria coastal train, `ahwa` chess tables, and daughter inheritance fairness. Verify Cairo/Delta tone.
- **`IN`:** References monsoon lanes, Diwali diya glazing, gully cricket, tiffin sharing, competitive entrance exam anxiety, UPI collect-QR scams, Mumbai/metro rush, RWA rainwater harvesting, mutual-fund SIP vs intraday trading, HbA1c checks, and classical vocal circles. Confirm Mumbai vs Bengaluru specifics feel balanced.
- **`PH`:** References sari-sari stalls, typhoon knots, graveyards/BPO student shifts, padala/OFW separation dilemmas, barangay flood pumps, videoke curfew balance, parol lantern making, and balikbayan practicality. Verify Metro Manila vs provincial balance.
- **`ID`:** References `gotong royong` neighborhood cleanups, Pasar Baru spice weighing, angklung, `angkot` vans, `warnet` cafés, PayLater traps, `mudik` homecoming buses, `arisan`, flood-zone home checks, `warung`, BPJS queues, RW mediation, and batik co-ops.
- **`BR`:** References neighborhood futsal, pandeiro/choro circle, `pipa` line safety, padaria `pão de queijo`, ENEM pressure, `Pix` dinner splits, MEI permit vs informal cash, condominium assemblies, SUS vs private plans, and INSS contribution audits.
- **`MX`:** References `tianguis`, panadería `conchas`, `{holidayName}` altar/ofrenda tales, UNAM cram trade-offs, informal `tandas`, `sobremesa` career talks, cross-border tax compliance, earthquake retrofit pools, quinceañera credit pressure, IMSS waits, and Alameda chess.
- **`US`:** References cul-de-sac lemonade stands, library rocket workshops, FAFSA vs community-college transfers, auto-loan traps, gig depreciation, HSA deductibles, suburban zoning townhalls, 401(k) matches, HOA lawn rules, and Medicare network shopping.
- **`CA`:** References shinny pond ice, maple sugarbush camps, French immersion, seasonal hockey gear swaps, co-op degrees, TFSA vs condo bidding wars, seasonal light lamps, daycare co-ops, cottage maintenance agreements, RRSP drawdown math, curling, and winter tires.
- **`GB`:** References conker hunts, parish letterpress, school tuck shops, Guy Fawkes sparklers, sixth-form cold walks, Monzo budgeting, rail strikes, corner pub etiquette, leasehold service-charge audits, NHS dental waits, ISA vs property flips, and allotments.
- **`FR`:** References boulangerie errands, `mercredi` judo, red-ink `Brevet` grading, CROUS canteens, transit strikes, Lydia splits, 35-hour work protections, AMAP vegetable baskets, workplace mediation (`grève`), `mutuelle` dental/optical, pension quarter buybacks, and pétanque.
- **`DE`:** References fourth-grade *Radführerschein*, *Verein* workshops, *Pfand* bottle deposits, forest kindergartens, *Abitur* vs *Meister* dual apprenticeship, *Schwarzfahren*, *WG* roommate castings, *Mietvertrag* tenant union checks, *Kur* recovery leave, *Elternzeit*, *Sonntagsruhe*, *Schrebergarten*, and *Vorsorge*.
- **`JP`:** References *randoseru* walking groups, summer robotics kits, classroom sweeping, *matsuri* goldfish scooping, *bukatsu* vs *juku* exhaustion, *konbini* counter etiquette, homemade bento, *shukatsu*, *nomikai* last trains, emergency kits, shrinking suburban build values, *akiya* restoration, *teinen* consulting, and *radio taiso*.
