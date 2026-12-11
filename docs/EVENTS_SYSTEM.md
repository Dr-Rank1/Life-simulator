# Life Event & Narrative Engine Documentation (`docs/EVENTS_SYSTEM.md`)

> **Location:** Consolidated documentation for narrative events stored in `app/src/main/assets/data/events/`.  
> **Target:** Game designers, narrative writers, developers, and AI assistants.

---

## 1. Overview & Architecture

Narrative **life events** are the storytelling backbone of Maisha. Each turn (calendar year), after domain engines update character stats, the `EventRepository` queries the merged pool of authored events. Eligible events are filtered by age, career status, education level, relationship gates, and country restrictions, then interpolated with authentic local tokens (transport, exams, banking apps) before being presented in the full-screen `StoryScene` (`EventDialogStyled` + `StorySceneBackdrop`) with 8 category Canvas scenes, typewriter reveal, sticky numbered `LedgeCard` choices, and an in-screen Result card morph.

System-generated mechanical events (such as national exam results, corporate promotions, firings, corporate downsizing, and relocation job offers) are generated directly in domain engines (`EducationEngine`, `CareerEngine`, `RelocationEngine`, `LegacyEngine`). Narrative events live in 20 specialized JSON asset packs.

```mermaid
flowchart TD
    JSON[20 JSON Event Packs in assets] --> Repo[EventRepository.loadAllFromAssets]
    Repo --> Filter{getEligibleEvents}
    Filter -->|Check Age Range| G1[Age Gating]
    Filter -->|Check Tags: requires_job, education, etc.| G2[State & Career Gating]
    Filter -->|Check Country: restrictedToCountry| G3[Country Gating]
    G1 & G2 & G3 --> EligiblePool[Filtered Eligible Event Pool]
    EligiblePool --> Picker[pickRandomEvent Weighted Roll]
    Picker --> Interpolator[FlavorInterpolator]
    Interpolator -->|Inject {transportMode}, {moneyApp}, etc.| LocalizedEvent[Localized LifeEvent]
    LocalizedEvent --> UI[StoryScene / EventDialogStyled]
```

---

## 2. Event Pack Inventory (20 JSON Files, 674 Total Events)

All narrative event packs reside in `app/src/main/assets/data/events/` (including 52 `_world` twins and 6 `scheduled_only` consequence events; see [`EVENT_COVERAGE.md`](EVENT_COVERAGE.md) for age/country/category breakdowns):

| File | Scope / Theme | Event Count | Typical Age Range | Primary Gates & Tags |
|---|---|:---:|:---:|---|
| `starter_events.json` | Newborn, infant, and toddler moments | 29 | 0–5 | Baby milestones, parenting interactions |
| `education_events.json` | School life, exam preparations, homework dilemmas | 35 | 6–22 | `education`, `study_effort` |
| `school_life_events.json` | Classmate secrets, study circles, cultural days, rockets, exam walks, relays | 24 | 6–18 | `education`, classmates roster interactions |
| `career_events.json` | Workplace dilemmas, hackathons, whistleblower audits, exchange residencies, union pacts | 46 | 18–70 | `career`, `requires_job`, `work_effort` |
| `wave4_workplace_events.json` | Advanced corporate politics, PIPs, boss interactions | 9 | 18–65 | `requires_job`, `target: "boss"`, corporate tracks |
| `wave4_side_hustle_events.json`| Freelancing, streaming, craft businesses | 7 | 14–60 | Side hustle management |
| `wave4_hobbies_events.json` | Creative pursuits, sports, gaming, outdoor activities | 8 | 8–80 | Leisure, skill gates & consequences |
| `relationship_events.json` | Family pilgrimages, botanical picnics, ancestral proverbs, sibling ventures, golden banquets | 48 | 13–90 | `relationship`, `target`, `requires_spouse`, `requires_child`, `requires_parent` |
| `wave4_love_sex_events.json` | Intimate romance, relationship tests, proposals | 7 | 16–70 | `requires_spouse`, `requires_partner` |
| `wave4_children_events.json` | Parenting dilemmas, child milestones, family drama | 8 | 18–80 | `requires_child`, `target: "child"` |
| `finance_events.json` | Money windfalls, rotating credit payouts, green bonds, artisan credit, land syndicates, digital savings vaults | 54 | 18–85 | `finance`, wealth thresholds |
| `crime_events.json` | Street crime encounters, counterfeit transit passes, phishing alerts, pickpocket chases, wildlife trafficking | 22 | 14–70 | `crime`, law enforcement encounters |
| `wave4_crime_events.json` | Underworld syndicates, heist planning, prison life | 7 | 16–70 | `crime`, `incarcerated` |
| `midlife_events.json` | Midlife crises, career shifts, health warnings | 25 | 35–65 | Mature adulthood dilemmas |
| `general_events.json` | Broad cross-cutting life moments (largest pool) | 189 | 6–90 | Universal + country/world twin experiences |
| `holiday_events.json` | Country holiday celebrations, homecomings, midnight vigils, charity drives | 19 | 4–90 | `holiday`, holiday cooldowns |
| `legacy_events.json` | Contested will summons/mediation/verdict chain, heirloom discoveries & auctions, estate boundary/restoration | 10 | 12–120 | `family`, `finance`, `scheduled_only`, `requires_flag_contested_will_dispute` |
| `wave3_events.json` | Specialized medical, legal, and lifestyle dilemmas | 15 | 18–80 | Wave 3 system integrations |
| `narrative_arcs_events.json` | Cohesive multi-year narrative story arcs and country-authentic life stage milestones | 67 | 5–95 | `one_time`, `requires_event_<id>`, `requires_flag_<flag>`, `education`, `requires_job`, `holiday` |
| `wildcard_twists_events.json` | Bizarre inheritances, vintage scooters, raptor rescues, seed vaults, submarines, geodes, street murals | 45 | 8–95 | `one_time`, `requires_event_<id>`, `requires_flag_<flag>`, `education`, `holiday` |

---

## 3. JSON Schema Specification

### Root Structure
```json
{
  "events": [
    /* Array of LifeEvent objects */
  ]
}
```

### `LifeEvent` Object
| Field | Type | Required | Default | Description |
|---|---|:---:|:---:|---|
| `id` | `String` | Yes | — | Globally unique identifier across all event files. |
| `minAge` | `Int` | Yes | — | Minimum character age (inclusive) for eligibility. |
| `maxAge` | `Int` | Yes | — | Maximum character age (inclusive) for eligibility (`>= minAge`). |
| `text` | `String` | Yes | — | Narrative prompt shown to player (`<= 280` chars). Supports all 13 Schema 2.0 flavor tokens. |
| `choices` | `EventChoice[]`| Yes | — | Array of at least one selectable choice. |
| `weight` | `Int` | No | `1` | Relative weighting in `pickRandomEvent`. Must be `>= 1` unless `scheduled_only`. |
| `tags` | `String[]` | No | `[]` | Validated gating, safety comfort, and classification tags (see `EventTagRegistry`). |
| `restrictedToCountry` | `String` | No | `null` | ISO-3166-1 alpha-2 code (e.g. `"KE"`). Requires an accompanying `<id>_world` twin. |
| `target` | `String` | No | `null` | **Schema 2.0:** NPC role binding (`parent`, `spouse`, `bestFriend`, `friend`, `sibling`, `boss`, `rival`, `child`) powering `{npcName}`, portraits, and relationship deltas. |
| `requires_event` | `String` | No | `null` | **Schema 2.0:** Optional prerequisite event ID (in addition to `requires_event_<id>` tags). |

### `EventChoice` Object
| Field | Type | Default | Description |
|---|---|---|---|
| `label` | `String` | — | Choice button label (`<= 40` chars authored). |
| `resultText` | `String` | — | Narrative recap prepended to event journal (or overridden by selected `EventOutcome`). |
| `statEffects` | `Map<String, Int>`| `{}` | Clamped deltas for: `health`, `happiness`, `smarts`, `looks`, `money`, `karma`. |
| `requires` | `String[]` | `[]` | **Schema 2.0:** Condition expressions (`skill:GUITAR>=3`, `trait:SMOOTH_TALKER`, `stat:smarts>=60`, `cash>=5000`, `flag:foo`, `asset:CAR`, `relation:spouse`, `age>=18`, `country:KE`, `!negated`). Locked choices remain visible with a formatted lock pill. |
| `requires_event` | `String` | `null` | **Schema 2.0:** Per-choice prerequisite event ID gating unlock. |
| `karmaEffect` | `Int` | `0` | **Schema 2.0:** Direct karma delta (`0..100` clamped). |
| `skillXp` | `Map<String, Int>` | `{}` | **Schema 2.0:** Skill XP awards keyed by `SkillType` (`GUITAR`, `COOKING`, `MARTIAL_ARTS`, `PROGRAMMING`, `WRITING`). |
| `outcomes` | `EventOutcome[]` | `[]` | **Schema 2.0:** Weighted outcomes with conditional weight modifiers (`"+10 if skill:PROGRAMMING>=2"`), rolled once per pick. |
| `visibleOdds` | `Boolean` | `false` | **Schema 2.0:** Displays qualitative risk indicator (`Safe`, `Risky`, `Long shot`) computed from live character weights. |
| `schedules` | `ScheduledEventSpec[]` | `[]` | **Schema 2.0:** Delayed consequences `{eventId, afterYears: [min, max], probability, hint}` persisted to `Character.pendingEvents`. |
| `relationshipEffect` | `Int` | `0` | **Schema 2.0:** Relationship delta routed automatically to the NPC resolved by `event.target` (including `boss` / `bestFriend` / `rival`). |
| `gpaEffect` | `Float` | `0.0` | Delta applied to student GPA (0.0 to 4.0 scale). |
| `familyRelationshipEffect` | `Int` | `0` | Delta to parent relationship levels. |
| `siblingRelationshipEffect` | `Int` | `0` | Delta to sibling relationship levels. |
| `spouseRelationshipEffect` | `Int` | `0` | Delta to spouse/partner relationship level. |
| `performanceEffect` | `Int` | `0` | Delta to job performance rating. |
| `conditionEffect` | `Int` | `0` | Delta to asset condition percentage. |
| `targetAssetType` | `String` | `null` | Asset type for condition effect (e.g. `"HOUSE"`, `"CAR"`). |
| `universityCourse` | `String` | `null` | Major name to trigger university enrollment flow. |
| `careerTrackStart` | `String` | `null` | Post-grad career track offer (e.g. `"SOFTWARE"`, `"MEDICAL"`). |
| `triggersHaveChild` | `Boolean` | `false` | Triggers the pregnancy / birth sequence. |
| `triggersCrime` | `String` | `null` | Initiates criminal action: `"PICKPOCKET"`, `"SHOPLIFT"`, `"FRAUD"`. |
| `triggersIllnessRoll` | `Boolean` | `false` | Forces an immediate illness roll. |
| `doctorCareTier` | `String` | `null` | Initiates healthcare flow: `"free"`, `"private"`, `"alternative"`. |
| `relocateToCountry` | `String` | `null` | Triggers international relocation to target country code. |
| `setsConsequenceFlag` | `String` | `null` | Sets a persistent narrative consequence flag on character state. |
| `clearsConsequenceFlag` | `String` | `null` | Clears a consequence flag from character state. |
| `parentalTrustEffect` | `Int` | `0` | Delta applied to minor's parental trust score (0 to 100). |
| `aptitudeBoost` | `String` | `null` | Childhood aptitude name to boost or discover (`ATHLETICS`, `ARTS_MUSIC`, etc.). |

---

## 4. Gating Tags Reference

Tags are evaluated by `EventRepository` against the active `Character` state:

| Tag | Gate Evaluation Condition |
|---|---|
| `one_time` | Fires at most once per life. Tracked in `character.triggeredEventIds`. |
| `scheduled_only` | **Schema 2.0:** Excluded from random annual draws; only fires when triggered from `Character.pendingEvents` via `choice.schedules`. |
| `requires_event_<id>` | Prerequisite event gating. Only eligible if event `<id>` was triggered in this life (`id in triggeredEventIds`). Used to construct multi-year story arcs. |
| `conflicts_with_event_<id>` | Mutually exclusive narrative branching. Ineligible if event `<id>` was triggered in this life. |
| `requires_flag_<flag>` | Consequence flag gating. Character must possess consequence flag `<flag>` on `character.consequenceFlags`. |
| `conflicts_with_flag_<flag>` | Flag exclusivity gating. Ineligible if character possesses consequence flag `<flag>`. |
| `requires_aptitude_<apt>` | Childhood aptitude gating. Requires `character.education.childhoodAptitude == <apt>`. |
| `requires_clique_<clique>` | School clique gating. Requires `character.education.schoolClique == <clique>`. |
| `education` | Requires active enrollment in Primary, Secondary, or University (`passesEducationGate`). |
| `requires_job` | Requires current employment (`passesCareerGate`). |
| `requires_military` | Requires active employment in a military role (`passesMilitaryGate`). |
| `requires_vehicle` | Requires owning a `CAR` or `MOTORBIKE` asset (`passesVehicleGate`). |
| `requires_business` | Requires owning at least one `Business` (`passesBusinessGate`). |
| `requires_office` | Requires holding an elected `PoliticalOffice` (`passesOfficeGate`). |
| `requires_social_media` | Requires an active social media account (`passesSocialMediaGate`). |
| `requires_skill_<TYPE>_<LVL>` | Requires `SkillProgress` for `<TYPE>` (`GUITAR`, `COOKING`, `MARTIAL_ARTS`, `PROGRAMMING`, `WRITING`) at level `>= <LVL>`. |
| `requires_incarcerated` | Only eligible while incarcerated (non-incarcerated events are blocked while imprisoned). |
| `requires_spouse` | Character must have an active spouse. |
| `requires_married` | Character must be legally married. |
| `requires_child` | Character must have at least one living child. |
| `requires_parent` | Character must have a living Mother or Father in `family`. |
| `requires_child_toddler` / `requires_child_primary` / `requires_child_teen` / `requires_child_school_age` | Character must have a living child in that age bracket. |
| `requires_single` | Character must not have an active romantic partner. |
| `requires_friend` / `requires_best_friend` / `requires_enemy` / `requires_pet` | Requires corresponding `RelationType` or `Pet` presence. |
| `requires_mixed_heritage` / `requires_mixed_heritage_child` | Requires mixed-country heritage context or mixed-heritage child. |
| `requires_relocation` / `requires_expat` / `requires_non_citizen` | Requires prior relocation or living abroad without citizenship. |
| `finance` | Requires owning assets, savings/portfolio, or meeting net asset/cash threshold. |
| `requires_rental` / `requires_portfolio` | Requires owning a leased property or active investment portfolio. |
| `holiday` | Country holiday event; subject to 3-year cooldown via `lastHolidayAge`. |
| `positive` / `negative` | Karma weighting bias (`karma > 80` boosts positive `1.5x`; `karma < 20` boosts negative `1.5x`). |
| `study_effort` | Choice labels parse for study intensity (slacker, normal, grind). |
| `work_effort` | Choice labels parse for career effort (coast, normal, grind). |
| `exam_system` / `career_system` / `relocation_system` / `politics_system` | Excluded from the random narrative pool (emitted directly by domain engines). |
| `content_violence_crime` / `content_mature_romance` / `content_substance_use` / `content_death_self_harm` | Opt-out filters controlled via **Settings -> Content comfort** (`ContentComfortSettings` in `ContentSafetyCatalog`). Required on matching sensitive events (`ContentSafetyAuditTest`). |
| `content_self_harm_support` | Displays the accessible **Need support?** global helpline link (`https://findahelpline.com`) in `StoryScene` without describing actionable methods. |

---

## 5. Country Flavor & Schema 2.0 Placeholders

Authors should avoid hardcoding nation-specific terms in universal events. Instead, use dynamic curly-brace tokens resolved at runtime by `FlavorInterpolator` using `Character`, `TargetRoleResolver`, and `CountryCatalog.flavorFor(countryCode)`:

| Placeholder | Token Source Field | Kenya (`KE`) | Nigeria (`NG`) | USA (`US`) | Philippines (`PH`) |
|---|---|---|---|---|---|
| `{transportMode}` | `commonTransportMode` | matatu | danfo | school bus | jeepney |
| `{primaryExam}` | `primaryExamName` | KCPE | BECE | State Assessment | NAT |
| `{secondaryExam}` | `secondaryExamName` | KCSE | WAEC | SAT | NAT Grade 12 |
| `{moneyApp}` | `popularMoneyAppOrBank` | M-Pesa | OPay | Venmo | GCash |
| `{greeting}` | `greetingPhrase` | Habari | Sannu | Hey | Kumusta |
| `{holidayName}` | `HolidayFlavor.name` | Jamhuri Day | Independence Day | Thanksgiving | Independence Day |
| `{holidayDescription}` | `HolidayFlavor.approxAgeRelevantDescription` | *(Resolved country holiday summary)* | *(Resolved country holiday summary)* | *(Resolved country holiday summary)* | *(Resolved country holiday summary)* |
| `{city}` | `CountryFlavor.majorCity` | Nairobi | Lagos | New York | Manila |
| `{currency}` | `Country.currency` | KES | NGN | USD | PHP |
| `{name}` | `Character.name` | *(Player name)* | *(Player name)* | *(Player name)* | *(Player name)* |
| `{npcName}` | `TargetRoleResolver` (`event.target`) | *(Bound NPC name)* | *(Bound NPC name)* | *(Bound NPC name)* | *(Bound NPC name)* |
| `{partnerName}` | `Character.spouse()?.name` | *(Spouse name or partner fallback)* | *(Spouse name or partner fallback)* | *(Spouse name or partner fallback)* | *(Spouse name or partner fallback)* |
| `{employer}` | `CareerState.companyName` | *(Current company or job title)* | *(Current company or job title)* | *(Current company or job title)* | *(Current company or job title)* |

### Example Schema 2.0 Event (Conditions, Weighted Outcomes, Odds, Target & Delayed Consequence)
```json
{
  "id": "boss_budget_pitch_example",
  "minAge": 20,
  "maxAge": 65,
  "target": "boss",
  "tags": ["career", "requires_job"],
  "text": "{name} meets {npcName} at {employer} in {city} to pitch a {currency} budget shift.",
  "choices": [
    {
      "label": "Pitch smooth talker deal",
      "requires": ["trait:SMOOTH_TALKER", "cash>=5000"],
      "relationshipEffect": 6,
      "karmaEffect": 2,
      "skillXp": { "WRITING": 5 },
      "statEffects": { "money": 15000 },
      "resultText": "{npcName} signs off immediately."
    },
    {
      "label": "Audit system proposal",
      "visibleOdds": true,
      "outcomes": [
        {
          "id": "clean_approval",
          "weight": 55,
          "modifiers": ["+15 if skill:PROGRAMMING>=2", "+10 if stat:smarts>=60"],
          "statEffects": { "money": 12000, "smarts": 3 },
          "karmaEffect": 3,
          "schedules": [
            {
              "eventId": "consequence_work_review",
              "afterYears": [1, 2],
              "probability": 0.9,
              "hint": "{npcName} noted how you handled that review at {employer}."
            }
          ],
          "resultText": "{npcName} praises your clear code audit in {city}."
        },
        {
          "id": "needs_revision",
          "weight": 45,
          "statEffects": { "happiness": -3 },
          "resultText": "{npcName} asks for another revision pass."
        }
      ],
      "resultText": "You present the technical audit."
    }
  ]
}
```

### Example Universal Event
```json
{
  "id": "teen_commute_hustle",
  "minAge": 14,
  "maxAge": 17,
  "weight": 3,
  "text": "On your morning {transportMode} ride, classmates are bragging about quick cash earned via {moneyApp}.",
  "tags": ["education"],
  "choices": [
    {
      "label": "Ask how it works",
      "statEffects": { "money": 1500, "smarts": 1 },
      "resultText": "You downloaded the app and picked up some basic hustle tips."
    },
    {
      "label": "Review your {secondaryExam} notes instead",
      "statEffects": { "smarts": 2 },
      "resultText": "You ignored the chatter and studied hard for the {secondaryExam}."
    }
  ]
}
```

---

## 6. Authoring & Verification Checklist

1. **Pick the Right Pack:** Place the event in the appropriate JSON file based on its theme across the 20 packs.
2. **Globally Unique ID:** Ensure the `id` is unique across all 20 event packs.
3. **Age & Length Bounds:** Keep `0 <= minAge <= maxAge <= 125`, event `text <= 280` chars, and every `choice.label <= 40` chars.
4. **Appropriate Gating & World Twins:** Add tags like `education` or `requires_job` (or `target`) to prevent nonsensical contexts. Every `restrictedToCountry` event must have a `<id>_world` twin with `restrictedToCountry: null`.
5. **Universal & Schema 2.0 Placeholders:** Use `{name}`, `{npcName}`, `{partnerName}`, `{employer}`, `{city}`, `{currency}`, `{transportMode}`, `{secondaryExam}`, `{moneyApp}`, `{primaryExam}`, `{greeting}`, `{holidayName}`, `{holidayDescription}` instead of hardcoded terms.
6. **Valid Conditions, Effects & JSON:** Every choice must produce an effect or weighted outcome; condition strings (`requires`) and weighted modifiers (`outcome.modifiers`) must parse via `EventConditionEngine`; money effects stay within safe `EconomyScaler` bounds.
7. **Linter & Safety Gates:** Run `.\gradlew.bat lintEvents` (runs `EventContentLintTest` + `ContentSafetyAuditTest`) and `GlobalContentCoverageTest` to verify all 20 event packs pass every Schema 2.0 check, resolve tokens for all 15 countries + `XX`, carry required `content_*` tags, and contain zero unsafe self-harm descriptions (see [`CONTENT_SAFETY.md`](CONTENT_SAFETY.md)).

---

## 7. Multi-Year Storyline Arcs & Callbacks

The narrative engine features cohesive 2- and 3-step storyline arcs and consequence-flag callbacks that tie early life choices into late-life payoffs:

1. **School Bully to Logistics Fleet Partner (`arc_bully_reunion_1..3`):**
   - Triggered by `requires_flag_stoodUpToBully` in early adulthood.
   - Meeting your former elementary school rival at a {transportMode} terminal, reconciling over tea, co-founding a regional logistics company via {moneyApp}, and ultimately securing a municipal public transit franchise.
2. **Rotating Cooperative Chama Savings Circle (`arc_family_chama_1..3`):**
   - Joining a multi-generational family rotating credit group via {moneyApp}.
   - Navigating personal liquidity vs. family emergency tuition support when your rotation arrives.
   - Celebrating a 10-year cooperative dividend and acquiring commercial land near transit hubs.
3. **Corporate Mentorship & Succession Legacy (`arc_mentor_legacy_1..3`):**
   - Guided by a retiring department veteran through executive politics.
   - Stepping up to lead the business unit upon the mentor's departure, and eventually paying it forward to a new junior associate decades later.
4. **Diaspora Bridge & Cross-Border Endowment (`arc_expat_bridge_1..3`):**
   - Living abroad, sending mobile remittances via {moneyApp} to fund community solar and library construction back home.
   - Visiting home for community celebrations and establishing a matched bilateral scholarship endowment.
5. **Reformed Transit Courier Anti-Fraud Advisory (`arc_reformed_courier_1..3`):**
   - Handed an unmarked drive on the {transportMode}, aiding federal transit detectives in taking down a counterfeiting ring.
   - Transitioning into an expert cyber-fraud advisory role protecting daily mobile commerce merchants.
6. **Civic Solar Microgrid & Energy Democracy (`arc_civic_green_energy_1..3`):**
   - Crowdfunding a rooftop neighborhood solar array on {moneyApp} during grid blackouts.
   - Expanding to power local streetlights and clinics, and advising national renewable energy commissions.
7. **Student Press Leaks & Open-Source Integrity (`arc_student_paper_1..3`):**
   - Uncovering misallocated school activity fund receipts on the morning {transportMode}.
   - Publishing the leaked audit in the independent student gazette (`published_student_leak`) and winning a national press symposium fellowship while revising for {secondaryExam}.
   - Leading an open-source civic reporting lab or endowing a youth journalism scholarship via {moneyApp}.
8. **Cross-City Transit Romance & Public Art Legacy (`arc_rail_romance_1..3`):**
   - Striking up an electric connection with an artist sketching on the long-distance {transportMode} during {holidayName}.
   - Navigating weekend commutes, leasing a shared urban studio (`transit_romance_committed`), and managing savings on {moneyApp}.
   - Celebrating a tenth-anniversary station mural unveiling and endowing a community youth art studio.
9. **Ancestral Well & Agro-Solar Cooperative (`arc_ancestral_well_1..3`):**
   - Mobilizing family funds on {moneyApp} to drill a deep solar-powered borehole during severe rural drought (`sponsored_ancestral_well`).
   - Transporting surplus organic vegetables by {transportMode} to city markets and piping clean water free to primary schools during {primaryExam}.
   - Transforming the venture into a nationally recognized agro-ecological training center.
10. **Open Transit Automation & Statutory Mobility Standard (`arc_tech_automation_1..3`):**
    - Writing an open vehicle dispatch and traffic synchronization algorithm for daily {transportMode} operators (`authored_transit_engine`).
    - Defending open-source code rights in court against corporate litigation with pro-bono digital civil liberties lawyers (`defended_open_transit`).
    - Standardizing the protocol as the official national open-data backbone for metropolitan mobility.
11. **Counterfeit Bond Sting to Forensic Anti-Fraud Leadership (`arc_counterfeit_syndicate_1..3`):**
    - Handed forged government bond coupons near the transit terminal to cash on {moneyApp}; alerting financial detectives (`whistleblew_counterfeit_ring`).
    - Standing firm on the witness stand against syndicate intimidation under federal protection (`testified_court_syndicate`).
    - Directing nationwide anti-fraud training for banking alliances and engineering cryptographic bond validation protocols.
12. **High-Altitude Marathon to Mountain Ultramarathon (`arc_marathon_journey_1..3`):**
    - Training along the {transportMode} highway for the national marathon held during {holidayName} (`marathon_devotee`).
    - Conquering high-altitude alpine trails, coaching youth runners preparing for {secondaryExam} athletics trials, and competing in an 80km ultramarathon (`ultramarathon_athlete`).
    - Crossing the alpine summit finish line, partnering with sports foundations, and building community running tracks.
13. **Heritage Craft Workshop to Global Living Treasure (`arc_artisan_guild_1..3`):**
    - Rescuing a historical master woodcarving shop facing eviction near the {transportMode} depot (`partnered_artisan_shop`).
    - Fulfilling an international eco-resort commission and organizing twenty neighborhood youth into an accredited guild (`accredited_craft_guild`).
    - Achieving recognition as a Living Cultural Heritage Treasure, establishing an endowed design academy, and touring global museums.
14. **Wildcard Curiosities, Twists & Rescues (`wildcard_twists_events.json`):**
    - Dormant bank safe deposit boxes containing vintage gold sovereigns and historic surveys (`twist_mystery_safe_deposit_1..2`).
    - Viral street food recipes recorded during {holidayName} scaling into boutique kiosk franchises (`twist_viral_holiday_street_food_1..2`).
    - Vintage two-stroke scooter restorations (`twist_vintage_scooter_restoration`), injured balcony raptor rehabilitation (`twist_injured_hawk_balcony`), transit blitz chess hustles (`twist_plaza_chess_grandmaster_hustle`), 80-year-old heirloom crop seed vaults (`twist_ancestral_heirloom_seed_vault`), homemade river submersibles (`twist_backyard_submersible_river_run`), creek crystal geodes (`twist_rare_geode_creek_discovery`), lost commuter wallet rescues (`twist_lost_commuter_wallet_good_samaritan`), neighborhood artisan sourdough chains (`twist_artisan_sourdough_neighborhood_exchange`), underpass civic murals (`twist_underpass_mural_crowdfund`), and brass rooftop telescopes (`twist_brass_telescope_lunar_eclipse`).
15. **Generational Legacy, Contested Wills & Heirloom Vault (`legacy_events.json`):**
    - Scheduled 3-step contested-will chain triggered on uneven/disinherited succession (`legacy_contested_will_1_summons` &rarr; `legacy_contested_will_2_mediation` &rarr; `legacy_contested_will_3_verdict`, with the latter two marked `scheduled_only`), alongside heirloom acquisitions (`legacy_heirloom_compass_attic`, `legacy_heirloom_astrolabe_auction`, `legacy_heirloom_violin_tutor`, `legacy_heirloom_locket_letter`, `legacy_heirloom_chess_club`) and estate land stewardship (`legacy_estate_boundary_survey`, `legacy_estate_heritage_restoration`).
