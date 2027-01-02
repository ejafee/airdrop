# Airdrop

Airdrop is a native Android app (Java 17) built for Universiti Malaya (UM) under WIA2007 Mobile Application Development (Group 7). It helps students locate working campus water dispensers, report leaks or faults faster, add newly discovered dispenser points, track plastic bottle savings, and give JPPHB and faculty staff a prioritized maintenance view.

## SDG alignment

- **SDG 6 (Clean Water and Sanitation), Target 6.b and Target 6.5:** Supports student and staff participation in reporting, verifying, and maintaining campus drinking water dispensers.
- **SDG 13 (Climate Action), Target 13.3:** Encourages reusable bottle refills by tracking avoided single-use plastic bottles, estimated CO2 savings (`0.082 kg` per 500 ml equivalent), and estimated cost savings (`RM 2.00` per 500 ml equivalent).

## Modules and requirements

| Module | Coverage | What it does |
| --- | --- | --- |
| Module 1: Campus Map & FSKTM Pilot | `FR 1.1` to `FR 1.4` | UM-wide OSMDroid overview map with water filters (`All UM`, `FSKTM`, `Cold`, `Hot`, `Ambient`), reusable Nearest Dispenser lookup, FSKTM drill-down sheet with live online counts, offline 360 room view (`WebViewAssetLoader` + `pannellum.html`), live per-dispenser bottles saved and freshness timestamps, and crowdsourced Add Dispenser submissions with mandatory verification photo. |
| Module 2: Fault Reporting & Helpdesk | `FR 2.1` to `FR 2.3` | English and Bahasa Melayu fault reporting with draggable pin and live coordinates, 5-meter Haversine duplicate ticket merge incrementing `priorityCount`, and `Submitted -> Assigned -> Resolved` status tracking. |
| Module 3: AI Triage & Bottle Scan | `FR 3.1` to `FR 3.3` | Gemini REST API (`gemini-3.5-flash-lite:generateContent` via OkHttp + Gson) for grouping bilingual EN/BM complaints into urgency tiers (`URGENT`, `MODERATE`, `LOW`), daily maintenance priority brief, and optional bottle volume estimation (`250 ml`, `500 ml`, `1 L`). Includes a pure-Java deterministic offline fallback (`LocalFallbackSummarizer`). |
| Module 4: Check-In & Impact Tracker | `FR 4.1` to `FR 4.3` | 1-tap refill check-in (`250 ml`, `500 ml`, `1 L`) with 10-minute cooldown (no QR or NFC stickers required), direct commit from both Impact and the Map 360 sheet, Personal vs. FSKTM totals, badges, and campus leaderboard. |
| Module 5: Admin / JPPHB Dashboard | `FR 5.1` to `FR 5.3` | Open-first sorted repair queue, technician assignment, mandatory post-repair photo and resolution note before closing tickets, pending dispenser pin Approve/Reject review, KPI tiles, instant Student/Admin demo switch, and Switch Account / Sign Out route to `LoginFragment`. |

Non-functional requirements:
- **`NFR 1` (Performance):** Cold start, cached map load, and local interactions target `<= 2.5 s`. Measured on a Samsung Galaxy A53: `1.25 s` cold start, `0.10 s` resume.
- **`NFR 2` (Offline-first resilience):** Room stores seeded dispensers, open tickets, pending pins, check-ins, and user profiles locally so map browsing, nearest-dispenser math, 360 corridor previews, drafts, and check-ins work offline and persist across force-stop. `WorkManager` (`OfflineSyncWorker`) and `NetworkMonitor` trigger queue sync on reconnect when Firebase is configured.

## Tech stack

- **Language & UI:** Java 17, XML layouts, ViewBinding, Material Design 3, Fragments + Navigation Component, MVVM (`ViewModel` + `LiveData`).
- **Local storage & offline sync:** Jetpack Room (5 entities/DAOs seeded from `assets/seed_dispensers.json`), `WorkManager`, `ConnectivityManager` callback.
- **Mapping & 360 view:** OSMDroid (`osmdroid-android`, no billing required), offline `WebViewAssetLoader` serving `assets/panoramas/pannellum.html`.
- **AI & networking:** OkHttp + Gson calling Gemini REST API with `x-goog-api-key` header and automatic offline EN/BM fallback.
- **Optional cloud backend:** Firebase Authentication, Cloud Firestore (`dispensers`, `report_tickets`, `dispenser_requests`, `check_ins`, `users`), Firebase Storage, and FCM (auto-enabled only when a real `app/google-services.json` is present).

## Local setup and build

1. Clone this repository into a short folder path on Windows (for example `C:\Users\<you>\AndroidStudioProjects\airdrop`) to stay safely under Windows' 260-character path limit during Gradle builds.
2. Open the project in Android Studio and let Gradle sync (targets AGP `9.4.1`, Gradle `9.6.0`, Java 17 source/target, `minSdk 26`, `targetSdk 37`).
3. Optional keys (both files are gitignored; never commit them):
   - Add `GEMINI_API_KEY=<your_ai_studio_key>` to `local.properties` to turn on live Gemini responses. Without it, the app uses `LocalFallbackSummarizer`.
   - Add a real `app/google-services.json` from Firebase Console (package `my.edu.um.fsktm.airdrop`) to turn on live Auth, Firestore, Storage, and FCM sync. Without it, the app runs safely in local Room mode.
4. Build and run unit tests:
   ```powershell
   .\gradlew.bat assembleDebug testDebugUnitTest --no-daemon
   ```
   Current test suite status: **37/37 JUnit tests passing** (`AiSummaryEvalTest`, `DuplicateMergeTest`, `ImpactCalculatorTest`, `ImpactMathAndCooldownTest`, `LocalFallbackSummarizerTest`, `OfflineQueueLogicTest`, `ReportRulesTest`, `Wave0SmokeTest`). See [docs/TESTING_MATRIX.md](docs/TESTING_MATRIX.md) for the full FR/NFR matrix and [docs/AI_USAGE_LOG.md](docs/AI_USAGE_LOG.md) for Appendix 2(b) AI usage records.

## Contributors (WIA2007 Group 7)

| Member | Matric | Role | GitHub |
| --- | --- | --- | --- |
| Muhammad Faeyza Ashira | 24226508 | Group leader, Project manager, AI & Admin | [@ejafee](https://github.com/ejafee) |
| Yuda Sulthan Kamal | 24212069 | Software architect, Map & 360 viewer | [@YudaSK](https://github.com/YudaSK) |
| Muhammad Aulia Zulfadhli Sjamsudin | 24222534 | Backend & Database developer | [@Aulfadhlish](https://github.com/Aulfadhlish) |
| Zareef Nabil Haider | 24206189 | Frontend & UI/UX developer | [@zarraf-h](https://github.com/zarraf-h) |
| Thet Htun Oakar | 24209805 | System developer, Report & Impact | [@RORRE-ERROR](https://github.com/RORRE-ERROR) |
| Soo Kang Shi | 25005517 | QA tester & Documentation | [@sookangshi-sketch](https://github.com/sookangshi-sketch) |
