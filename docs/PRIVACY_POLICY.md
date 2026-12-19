# Privacy Policy — Maisha (Life Simulator)

**Last updated:** 18 December 2026  
**App Version:** 1.1.0 (build 4)  
**Package:** `com.maisha.game`  
**Repository:** [https://github.com/Dr-Rank1/Life-simulator](https://github.com/Dr-Rank1/Life-simulator)

Maisha (“the app”, “we”, “our”) is a single-player, offline-first life simulation mobile game for Android. This Privacy Policy explains what data the app uses, where it is stored, how optional network requests operate, and how your privacy is protected.

---

## 1. Local-First Gameplay & On-Device Storage

Maisha is built on an **offline-first** architectural philosophy. All gameplay rules, calculations, procedural portrait generation, and narrative event packs run locally on your device.

We store the following gameplay data strictly on your device using Android Room Database and Jetpack DataStore:
- **Character Save Slots:** Character attributes (stats, age, gender, country, education history, career state, assets, mortgages, relationship rosters, crime history, prison records) across three local save slots plus a dedicated local slot for the active **Daily Life** run.
- **Dynasty Records & Family Trees:** Ancestry lineages, generation numbers, family estates, heirlooms, and inheritance history.
- **Achievements, Collections & Streaks:** Unlocked trophies (`125` achievements), global Collections progress (ribbons, titles, portrait frames, heirlooms, countries, careers, and endings), tombstone ribbons, high scores, UTC Daily Life streaks, and weekly freeze state.
- **Preferences & Ad Pacing Timestamps:** Audio volume toggles, haptic vibration preferences, selected language, visual quality mode, onboarding status, gameplay tooltips, install timestamp, and non-PII local age-up/death counts used strictly on-device to enforce fair ad pacing limits.

This data never leaves your device unless you choose to share a life summary image or synchronize via Google Play Games Services.

---

## 2. Google Play Games Services v2 (Cloud Saves & Leaderboards)

Maisha integrates optional **Google Play Games Services v2** to enhance player experience:
- **Cloud Snapshots:** If you sign in to Google Play Games, your saved character slots and dynasty progression may be backed up to your personal Google Drive / Play Games cloud storage via `SnapshotsClient`. We do not operate custom backend servers to store or access this data.
- **Global Leaderboards:** Scores for *Net Worth*, *Longest Life*, *Generations Sustained*, *Peak Happiness*, and (when configured) *Daily Life Score* are submitted to official Google Play Games leaderboards when you are signed in. When unconfigured or offline, your Daily Life scores and personal bests stay strictly on-device. Data submission is governed by Google's Privacy Policy.

You can disconnect or manage your Google Play Games account at any time through the Google Play Games app or your Android system settings.

---

## 3. Optional Public Flavor Data Prefetching

To enrich gameplay with real-world names, news headlines, book titles, and museum exhibits, Maisha may optionally download public, non-personalized data in the background from the following public API endpoints:

| Service | Category / Purpose in Maisha |
|---|---|
| [Advice Slip](https://api.adviceslip.com/) | Parent and mentor advice quotes |
| [Open Trivia DB](https://opentdb.com/) | Academic exam question flavor |
| [NHTSA vPIC](https://vpic.nhtsa.dot.gov/api/) | Authentic vehicle make and model listings |
| [Evil Insult Generator](https://evilinsult.com/) | Street and playground conflict encounter text |
| [Gutendex](https://gutendex.com/) | Public-domain book titles for library reading |
| [ZenQuotes](https://zenquotes.io/) | Meditation and social media post flavor |
| [OpenStreetMap Nominatim](https://nominatim.openstreetmap.org/) | Realistic street names for real estate listings (cached locally per city) |
| [The Met Collection API](https://metmuseum.github.io/) | Museum and art gallery excursion titles |
| [FBI Wanted](https://api.fbi.gov/docs) | Sanitized news and law enforcement flavor |
| [Spaceflight News](https://api.spaceflightnewsapi.net/) | STEM workplace headlines and science news |

### Strict Privacy Protections for Flavor Requests:
- **No Personal Identifiable Information (PII):** These network requests send no account identifiers, character stats, device identifiers, IP geolocation queries, or gameplay state.
- **Locally Cached:** Content is stored locally in Room database cache and reused across sessions.
- **Zero Gameplay Blocking:** Gameplay never stalls waiting for network connectivity. If a request fails or the device is offline, Maisha uses bundled offline text catalogs.

---

## 4. Optional Random Name Generator

During character creation, tapping **Random Name** may optionally request a first and last name from the [Random User Generator](https://randomuser.me/).
- Only gender and nationality parameters (e.g. `nat=us` or `nat=br`) are included in the request.
- No user profile, device ID, or account data is transmitted.
- If the request fails, times out, or the device is offline, Maisha draws names from its bundled offline catalog of thousands of authentic names across 15 nations.

---

## 5. Advertising & Regional Consent Controls (Unity Ads)

Maisha displays ads provided by **Unity Ads**:
- **Ad Formats & Pacing:** Banners on the life summary screen, conservative policy-gated interstitial ads on age-ups (no interstitials on day one or the first 20 age-ups, at least 4 minutes apart, capped at 6 per session, and suppressed during active events, near death, or within 10 minutes of a rewarded ad), and optional user-initiated rewarded video ads for **Second Wind** (premature death revive), **Reroll Event Outcome** (once per event), and **Double Daily Life Reward** (`2x` Legacy Points on Daily Life summary).
- **EEA / UK Consent & Non-Behavioral Default:** Personalized advertising is **off by default** (`gdpr.consent = false`, `user.nonbehavioral = true`). In Settings &rarr; Privacy, players can explicitly enable or withdraw **Personalized Ads (EEA / UK Consent)** or enforce **Non-Behavioral Ads (Under-Age Mode)** at any time. Both flags are persisted in Android DataStore and applied before Unity Ads initialization (`UnityAds.setUserConsent`, `UnityAds.setNonBehavioral`, and `MetaData`).
- **Release Mode:** Debug builds use Unity test ads (`USE_TEST_ADS = true`); release builds disable test mode (`USE_TEST_ADS = false`) unless explicitly overridden at build time.
- **Ad-Free Option:** Players can permanently remove all banner and interstitial advertisements by purchasing the "Ad-Free Dynasty" unlock via Google Play Billing.
- **Data Collection by Unity Ads:** Subject to your consent settings, Unity Ads may collect advertising identifiers (e.g., Android Advertising ID), approximate location derived from IP, and technical device specifications as outlined in [Unity's Privacy Policy](https://unity.com/legal/privacy-policy).
- **User Control:** In addition to Maisha's in-app Privacy switches, you can reset or opt out of personalized advertising at any time via Android System Settings (`Settings` &rarr; `Google` &rarr; `Ads`).
- We do not sell, rent, or trade your personal data.

---

## 6. In-App Purchases (Google Play Billing)

Maisha offers optional digital purchases processed through **Google Play Billing** (`com.android.billingclient:billing-ktx`):
- **Transaction Processing:** All purchase transactions (such as consumable Dynasty Cash Vouchers, permanent Ad-Free unlocks, and Creator Passes) are executed directly and securely by Google Play.
- **No Financial Data Handled:** We do not collect, process, or store credit card numbers, banking details, or billing addresses. All payment data is handled exclusively by Google LLC under the [Google Payments Privacy Notice](https://payments.google.com/legaldocument?family=0.privacynotice).
- **Entitlement Verification:** Purchase tokens and receipts are queried locally via Google Play APIs to grant game entitlements (e.g., crediting country-scaled dynasty funds or suppressing Unity Ads banners and interstitials).

---

## 7. Local Device Notifications

If granted notification permissions on Android 13+ (API 33+), Maisha schedules contextual daily reminders (e.g. reminding you of your saved character's upcoming birthday) using Android's local **WorkManager**.
- Notifications are scheduled and generated 100% locally on the device.
- No external push notification servers or tracking tokens (e.g. FCM) are used.

---

## 8. Sharing, Feedback Diagnostics & In-App Reviews

When you tap **Share My Life** on the Life Summary or Tombstone screen:
- A graphic summary card is generated entirely in device memory.
- The image is saved temporarily to local device cache and opened via the standard Android System Share Sheet (`Intent.ACTION_SEND`).
- Maisha does not upload, track, or inspect your shared images.

When you optionally tap **Send Feedback & Diagnostics** in Settings:
- An anonymized text summary (`maisha_diagnostics.txt`) containing only app version, Android SDK level, device model, selected language, audio/accessibility/comfort settings, privacy flags, and slot occupancy counts is written to local app cache and shared via Android `FileProvider` (`Intent.ACTION_SEND`).
- No character names, financial balances, emails, save JSON payloads, or advertising identifiers are ever included. Nothing is sent automatically in the background.

Maisha also integrates **Google Play In-App Review** (`com.google.android.play:review-ktx`), strictly gated on-device so prompts are never shown on the first session, never after character death or negative events, and no more than once every 90 days.

When a health or crisis-themed story event displays a **Need support? Visit findahelpline.com** card, tapping it launches the external global directory (`https://findahelpline.com`) in your device browser via `Intent.ACTION_VIEW` with zero analytics, tracking parameters, or personal data transmitted by Maisha.

---

## 9. Children’s Privacy

Maisha is rated for teen/general audiences (12+ / IARC Teen). We do not knowingly solicit or collect personal information from children under 13 (or under the applicable age of digital consent in your jurisdiction). Players or guardians can toggle **Non-Behavioral Ads (Under-Age Mode)** in Settings &rarr; Privacy to lock Unity Ads into strictly non-personalized contextual serving alongside Unity Monetization Dashboard controls.

---

## 10. Changes to This Privacy Policy

We may periodically update this Privacy Policy to reflect codebase enhancements or regulatory adjustments. Any modifications will be posted to this document with an updated revision date.

---

## 11. Contact Information

If you have questions, feedback, or concerns regarding this Privacy Policy or Maisha's data practices, please open an issue on the official GitHub repository:

**Repository:** [https://github.com/Dr-Rank1/Life-simulator](https://github.com/Dr-Rank1/Life-simulator)
