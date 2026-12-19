# Google Play Data Safety Matrix — Maisha (`com.maisha.game`)

This document maps Maisha's actual code behavior (as of v1.1.0 / build 4) to Google Play Console **App content &rarr; Data safety** declarations so store disclosures stay 100% synchronized with implementation.

## 1. Summary Answers for Play Console

| Question | Answer | Notes |
| --- | --- | --- |
| Does your app collect or share any of the required user data types? | **Yes** | Via integrated third-party SDKs (Unity Ads, Google Play Billing, optional Google Play Games Services v2). Maisha operates **zero first-party backend or analytics servers**. |
| Is all of the user data collected by your app encrypted in transit? | **Yes** | Network security config clears cleartext HTTP (`usesCleartextTraffic="false"`), using HTTPS for Unity Ads, Play Services, and optional public flavor APIs. |
| Do you provide a way for users to request that their data is deleted? | **Yes (Partial / Local + Play Games)** | Players can permanently delete all local saves and settings via **Settings &rarr; Reset All Data**, and manage Play Games cloud data via Google Play Games account settings. |

## 2. Data Types Collected / Processed by Integrated SDKs

| Play Console Category | Data Type | Collected / Shared | Purpose | Optional? | Code Reference |
| --- | --- | --- | --- | --- | --- |
| **Device or other IDs** | Advertising ID / Instance ID | Shared via Unity Ads (when not non-behavioral) | Advertising / Marketing | User can opt out (Settings &rarr; Personalized Ads OFF by default, Under-Age Mode, or System Ad ID reset) | `AdManager.kt`, `SettingsRepository.kt` |
| **Location** | Approximate location (IP-derived) | Processed by Unity Ads SDK | Advertising, Fraud Prevention | Contextual/non-behavioral respects `user.nonbehavioral` | `AdManager.kt` |
| **Financial info** | Purchase history | Processed by Google Play Billing | App functionality (entitlements: Ad-Free, Creator Pass, Cash Vouchers) | Only when user initiates an IAP | `BillingManager.kt` |
| **App info and performance** | Diagnostics | Processed locally & shared **only** on user tap (**Send Feedback**); ad SDK load diagnostics in Unity Ads | App functionality, Developer support | Feedback sharing is 100% manual & opt-in via Android `FileProvider` | `FeedbackReportExporter.kt`, `AdManager.kt` |
| **App activity** | Installed app interactions / Game progress | Optional Play Games Services v2 (`SnapshotsClient`, `LeaderboardsClient`) when signed in | Cloud Save, Leaderboards, Achievements | Opt-in Google Play Games sign-in; primary save is local Room DB | `PlayGamesService.kt` |

## 3. Data NOT Collected

Maisha does **not** collect, transmit, or access:
- Precise GPS location
- Names, email addresses, phone numbers, or street addresses (character names are fictional, local-only, and stripped from diagnostic exports)
- Contacts, calendar, SMS, call logs, microphone audio, or camera photos (`READ_MEDIA_*` / `READ_EXTERNAL_STORAGE` are never requested)
- Web browsing history or cross-app tracking pixels
- First-party crash/analytics SDKs (no Firebase Analytics, Crashlytics, AppsFlyer, Adjust, etc.)

## 4. Network Endpoints Verification Checklist

Before submission, verify `app/src/main/res/xml/` network config and SDK manifests match:
1. Unity Ads `4.21.0` (`MetaData` `gdpr.consent`, `privacy.consent`, `user.nonbehavioral`, `privacy.useroveragelimit`)
2. Google Play Billing `8.0.0`
3. Google Play Games Services v2 (`20.1.2`)
4. Google Play In-App Review (`2.0.2`)
5. Read-only anonymous flavor APIs (cached in `Room`; zero player parameters attached): `api.adviceslip.com`, `opentdb.com`, `vpic.nhtsa.dot.gov`, `evilinsult.com`, `gutendex.com`, `zenquotes.io`, `randomuser.me`.
