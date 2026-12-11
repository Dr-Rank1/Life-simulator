# Maisha Content Safety & Comfort Audit (`docs/CONTENT_SAFETY.md`)

## 1. Executive Summary

- **Scope Audited:** All **613** authored story events across all **19** JSON event packs (`app/src/main/assets/data/events/*.json`), plus dynamically generated career/education/routine events (`CareerEngine`, `EducationEngine`, `RoutineDilemmaEngine`).
- **Suicide / Self-Harm Method Check:** **0** events across all 613 asset events and Kotlin domain generators contain suicide or self-harm method instructions or graphic self-harm descriptions.
- **Safe Messaging & Global Helpline:** Any event carrying `content_self_harm_support` or matching `ContentSafetyCatalog.requiresSelfHarmSupport(event)` displays an accessible **Need support?** action card inside `StoryScene` (`EventDialogStyled.kt`) linking directly to `https://findahelpline.com` via `Intent.ACTION_VIEW` (zero extra Android permissions or SDKs).
- **Dynamic Event Coverage:** `CareerEngine.buildOfficeRomanceEvent`, `CareerEngine.buildCorporateCrimeEvent`, and `CareerEngine.buildPoliceBulletinEvent` are also tagged and filtered dynamically by `ContentSafetyCatalog.isEventAllowed(...)`.

## 2. Comfort Filter Toggles & Tag Breakdown

Players control four independent opt-out toggles under **Settings -> Content comfort** (`ContentComfortSettings` in `SettingsRepository`):

| Toggle (`Settings > Content comfort`) | JSON Tag | Events Tagged |
|---|---|---:|
| **Violence and crime** | `content_violence_crime` | 64 |
| **Mature romance** | `content_mature_romance` | 2 |
| **Substance use** | `content_substance_use` | 6 |
| **Death and self-harm references** | `content_death_self_harm` | 5 |

> Automated enforcement in `ContentSafetyAuditTest` parses all 19 JSON asset packs on every test run and **fails** if any event matches a sensitive keyword rule without the corresponding `content_*` tag or describes actionable self-harm methods.

## 3. Complete Tagged & Flagged Event Catalog

| Asset File | Event ID | Added Comfort Tags | Summary |
|---|---|---|---|
| `career_events.json` | `politics_bribery_allegation` | `content_violence_crime` | A newspaper alleges you accepted a bribe from a contractor. Cameras wait outside your office. |
| `career_events.json` | `military_ambush_on_patrol` | `content_violence_crime` | Your patrol is ambushed. Gunfire erupts from the treeline. |
| `crime_events.json` | `prison_gang_recruitment` | `content_violence_crime` | A hardened inmate approaches you in the yard and asks whether you want protection — at a price. |
| `crime_events.json` | `prison_contraband_search` | `content_violence_crime` | Guards announce a surprise cell search. You notice something questionable tucked under a bunk nea... |
| `crime_events.json` | `prison_library_duty` | `content_violence_crime` | The prison librarian offers you a quiet shift sorting books and tutoring inmates who want to read. |
| `crime_events.json` | `prison_yard_fight` | `content_violence_crime` | Tension boils over in the yard and someone shoves you during an argument over food rations. |
| `crime_events.json` | `prison_family_visit` | `content_violence_crime` | A family member travels a long distance to visit you through the glass partition. |
| `crime_events.json` | `prison_letter_home` | `content_violence_crime` | You write a long letter home from prison. |
| `crime_events.json` | `prison_routine_2` | `content_violence_crime` | A new arrival looks lost at mealtime. Older inmates are already watching who sits where. |
| `crime_events.json` | `prison_routine_3` | `content_violence_crime` | The library cart stops at your block. Most books are falling apart. One title still looks unread. |
| `crime_events.json` | `prison_routine_4` | `content_violence_crime` | Yard time. A pickup game starts, then a foul turns into shoving. |
| `crime_events.json` | `prison_routine_5` | `content_violence_crime` | A job supervisor offers you kitchen duty — early mornings, extra food, and closer eyes on you. |
| `crime_events.json` | `prison_routine_6` | `content_violence_crime` | Lights-out is late because of a count discrepancy. Everyone is tired and rumour fills the dark. |
| `crime_events.json` | `prison_routine_7` | `content_violence_crime` | A counsellor schedules a short session. They ask if you have a plan for the first month after rel... |
| `crime_events.json` | `prison_routine_8` | `content_violence_crime` | A package from outside is delayed. Someone offers to 'speed it up' for a favour. |
| `crime_events.json` | `crime_counterfeit_money_app_scam` | `content_violence_crime` | While selling a used gadget, a prospective buyer shows a counterfeit confirmation screen on their... |
| `crime_events.json` | `crime_commute_pickpocket_standoff` | `content_violence_crime` | On a heavily crowded {transportMode}, you feel a hand slip into your jacket pocket attempting to ... |
| `crime_events.json` | `crime_neighborhood_watch_patrol` | `content_violence_crime` | Following a spate of nighttime break-ins, the neighborhood association organizes evening foot pat... |
| `crime_events.json` | `crime_transit_anonymous_whistleblower_drop` | `content_violence_crime` | A confidential contact slips you an encrypted memory card containing municipal kickback evidence,... |
| `crime_events.json` | `crime_counterfeit_commuter_pass_scam` | `content_violence_crime` | A shady peddler outside the {transportMode} terminal whispers that they have cloned monthly trans... |
| `crime_events.json` | `crime_phishing_money_app_alert` | `content_violence_crime` | Your phone buzzes with an urgent SMS claiming your {moneyApp} account is suspended, asking you to... |
| `crime_events.json` | `crime_street_market_pickpocket_chase` | `content_violence_crime` | At a crowded open-air market near the {transportMode} stop, a pickpocket snatches a grandmother's... |
| `crime_events.json` | `crime_illegal_wildlife_shipment_discovery` | `content_violence_crime` | Taking a shortcut through an industrial depot by the {transportMode} freight line, you hear distr... |
| `crime_events.json` | `crime_underground_gambling_den_raid` | `content_violence_crime`, `content_substance_use` | An acquaintance brings you to a secret basement dice game behind a neighborhood tavern. Suddenly,... |
| `education_events.json` | `school_bullying` | `content_violence_crime` | Older pupils mock your accent in the playground. A crowd gathers while you stand frozen. |
| `education_events.json` | `school_fight_serious` | `content_violence_crime` | A hallway argument with another pupil turns into a shove that knocks a teacher aside. Staff say t... |
| `education_events.json` | `severe_bullying_escalation` | `content_violence_crime` | The school bullies corner you in the changing rooms. They have pushed you too far this time. |
| `education_events.json` | `teen_school_beat_15` | `content_violence_crime` | A younger student is getting shoved near the lockers. Teachers are around the corner, not here yet. |
| `finance_events.json` | `petty_theft` | `content_violence_crime` | You return from work to find your gate open and some belongings missing. |
| `finance_events.json` | `landlord_squatters` | `content_violence_crime` | Neighbours report squatters in your rental after the lease ended. They refuse to leave. |
| `finance_events.json` | `invest_insider_trading_tip` | `content_violence_crime` | A contact offers an illegal insider tip that could double your portfolio overnight. |
| `finance_events.json` | `invest_pump_and_dump_scheme` | `content_violence_crime` | An online group invites you into a coordinated pump-and-dump. Easy money — illegal money. |
| `general_events.json` | `senior_scam_attempt` | `content_violence_crime` | A caller claims you won a lottery you never entered and asks for your bank details. |
| `general_events.json` | `crime_pickpocket_chance` | `content_violence_crime` | You're low on cash and spot an easy-looking wallet in a crowded market. |
| `general_events.json` | `crime_shoplift_temptation` | `content_violence_crime` | A shop attendant is distracted. A small item sits near the counter. |
| `general_events.json` | `adult_fraud_scam_email` | `content_violence_crime` | An email promises easy money if you 'help process a transfer'. |
| `general_events.json` | `phishing_email_moral` | `content_violence_crime` | An email claims you won a lottery you never entered. All it needs is your bank details to release... |
| `general_events.json` | `pet_cat_gift` | `content_death_self_harm` | Your cat drops a half-dead mouse at your feet and purrs proudly. |
| `general_events.json` | `br_football_rivalry` | `content_substance_use` | Derby day. Half the city wears one jersey; the other half wears the rival's. |
| `general_events.json` | `mx_dia_de_muertos` | `content_death_self_harm` | Día de Muertos arrives. Marigolds and ofrendas fill homes and plazas. |
| `general_events.json` | `gb_pub_quiz` | `content_substance_use` | Your local pub is hosting a quiz night. The prize is a round of drinks. |
| `general_events.json` | `de_oktoberfest_visit` | `content_substance_use` | Oktoberfest tents fill with music, pretzels, and raised Maß glasses. |
| `general_events.json` | `vehicle_fender_bender` | `content_violence_crime` | A minor fender bender at a junction. The other driver is already filming. |
| `general_events.json` | `vehicle_pulled_over_speeding` | `content_violence_crime` | Blue lights flash behind you. You were definitely over the limit. |
| `general_events.json` | `vehicle_joyride_temptation` | `content_violence_crime` | Friends dare you to race another car on an empty stretch of road. |
| `general_events.json` | `vehicle_checkpoint` | `content_violence_crime` | A police checkpoint stops traffic. Officers ask for papers and a breath test. |
| `holiday_events.json` | `holiday_season_7` | `content_death_self_harm` | An elder asks you to visit a grave or memorial during {holidayName}. The request is quiet and ser... |
| `midlife_events.json` | `college_reunion` | `content_substance_use` | Your university class reunion is this weekend. Names you haven't spoken in years appear on the gu... |
| `midlife_events.json` | `parent_health_crisis` | `content_death_self_harm` | Your parent is hospitalised suddenly. Decisions about care, bills, and siblings fall on your shou... |
| `narrative_arcs_events.json` | `arc_corporate_whistleblower_3` | `content_violence_crime` | The landmark corporate fraud trial concludes with extensive forfeitures. The court reviews petiti... |
| `narrative_arcs_events.json` | `arc_crime_smuggler_heist_1` | `content_violence_crime` | A shadowy broker approaches you near a commercial {transportMode} depot with a scheme: help diver... |
| `narrative_arcs_events.json` | `arc_crime_smuggler_heist_2` | `content_violence_crime` | Years after the depot incident, a regional crime syndicate traces you down, demanding a settlemen... |
| `narrative_arcs_events.json` | `arc_crime_smuggler_heist_3` | `content_violence_crime` | Having left the underworld far behind, your firsthand experience with port security makes you a s... |
| `narrative_arcs_events.json` | `arc_middle_school_bully_callback` | `content_violence_crime` | The school corridor is calm as you walk to your homeroom. Younger students know you as the brave ... |
| `narrative_arcs_events.json` | `arc_highschool_cheating_blackmail` | `content_violence_crime` | A classmate corners you near the {transportMode} terminal after school. They claim they saw your ... |
| `narrative_arcs_events.json` | `arc_reformed_courier_1` | `content_violence_crime` | While transferring between routes on the {transportMode}, a nervous stranger slips an unmarked le... |
| `narrative_arcs_events.json` | `arc_reformed_courier_2` | `content_violence_crime` | Investigators follow up on the transit incident. The contents you handled were connected to an in... |
| `narrative_arcs_events.json` | `arc_reformed_courier_3` | `content_violence_crime` | Years after the syndicate trial, a national cyber-security agency invites you to consult on anti-... |
| `narrative_arcs_events.json` | `arc_ancestral_well_2` | `content_death_self_harm` | The solar-powered well proves an extraordinary blessing! Irrigated crops flourish, and surplus pr... |
| `narrative_arcs_events.json` | `arc_counterfeit_syndicate_1` | `content_violence_crime` | Near the central {transportMode} terminal, an old associate hands you an embossed folder of forge... |
| `narrative_arcs_events.json` | `arc_counterfeit_syndicate_2` | `content_violence_crime` | Special prosecutors subpoena you as their star witness in the landmark counterfeit bond trial. Yo... |
| `narrative_arcs_events.json` | `arc_counterfeit_syndicate_3` | `content_violence_crime` | Following the syndicate's total dismantling, an international banking alliance appoints you as Le... |
| `school_life_events.json` | `school_life_bully_escalates` | `content_violence_crime` | The school bully corners you between buildings and demands your lunch money — or worse, your dign... |
| `wave3_events.json` | `expungement_petition` | `content_violence_crime` | A lawyer offers to help you petition to expunge your old criminal record. |
| `wave3_events.json` | `prison_expungement_workshop` | `content_violence_crime` | After release, a community center hosts a workshop on clearing your record and finding work. |
| `wave4_crime_events.json` | `wave4_crime_shoplift_opportunity` | `content_violence_crime` | A quiet corner in the market. The cashier is distracted. Your mind starts doing the math on risk ... |
| `wave4_crime_events.json` | `wave4_crime_pickpocket_tension` | `content_violence_crime` | In a crowded street, you feel invisible. The temptation is not the theft - it is the feeling of b... |
| `wave4_crime_events.json` | `wave4_crime_fraud_email` | `content_violence_crime` | A website looks official enough. The offer is too good. Your smarter instincts notice the scam - ... |
| `wave4_crime_events.json` | `wave4_crime_double_or_nothing` | `content_violence_crime` | After thinking about crime for years, you finally feel ready. The hard part is deciding whether t... |
| `wave4_crime_events.json` | `wave4_crime_cleanup_after_loss` | `content_violence_crime` | Something goes wrong. Not necessarily jail - just the feeling that your actions will catch up to ... |
| `wave4_crime_events.json` | `wave4_crime_peer_pressure` | `content_violence_crime` | Friends dare you to lift something small from a shop 'as a joke'. They already have their phones ... |
| `wave4_crime_events.json` | `wave4_crime_wrong_account` | `content_violence_crime` | A {moneyApp} transfer lands in your account by mistake. The name looks real. The amount is not sm... |
| `wave4_love_sex_events.json` | `wave4_love_careless_night` | `content_mature_romance` | The night feels unstoppable. You can keep it sweet and responsible, or you can ignore the risks b... |
| `wave4_love_sex_events.json` | `wave4_love_affair_temptation` | `content_mature_romance` | Someone shows interest that feels exciting. The problem is you are not single, and your choices w... |
| `wildcard_twists_events.json` | `twist_lucky_exam_pen` | `content_violence_crime` | A superstitious classmate corners you before the {primaryExam}, offering a battered ballpoint pen... |
| `wildcard_twists_events.json` | `twist_accidental_art_exhibit` | `content_substance_use` | At a contemporary gallery opening, you accidentally set your spilled cup and crushed sandwich on ... |
