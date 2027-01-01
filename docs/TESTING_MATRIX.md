# Airdrop Testing & Validation Matrix (WIA2007 Group 7)

Ready to paste into **Final Report Section 5 (Testing & Validation, 10%)**. Covers all **16 Functional Requirements (`FR 1.1`–`FR 5.3`)** and **2 Non-Functional Requirements (`NFR 1`, `NFR 2`)**.

**Test Run Summary (2027-01-01, branch `feat/tests-qa-docs` on merged `main`):**
- `.\gradlew.bat assembleDebug` → **BUILD SUCCESSFUL**
- `.\gradlew.bat testDebugUnitTest` → **25/25 PASS** (`DuplicateMergeTest`: 9, `ImpactMathAndCooldownTest`: 6, `OfflineQueueLogicTest`: 5, `AiSummaryEvalTest`: 3, `Wave0SmokeTest`: 2; `0` failures, `0` errors)
- `.\gradlew.bat assembleDebugAndroidTest` → **BUILD SUCCESSFUL** (instrumentation APK compiled cleanly; headless `emulator-5554` reported `unauthorized`, so on-device execution of `RoomDispenserDaoTest` and `MainFlowEspressoTest` is ready to run inside Android Studio or via `.\gradlew.bat connectedDebugAndroidTest` after authorizing an AVD/phone)

---

## Functional & Non-Functional Test Matrix

| ID | Requirement | Test Case | Test Type | Expected Result | Actual Result | Status |
| --- | --- | --- | --- | --- | --- | --- |
| **FR 1.1** | Display UM campus dispensers on OSMDroid map with filters | Launch `MapFragment`; toggle `All UM`, `FSKTM`, `Cold`, `Hot`, `Ambient` chips | Espresso + Device | Map loads UM pins + FSKTM bubble; filter chips narrow markers without crashing | `MainFlowEspressoTest` compiled (`R.id.osmdroidMapView`, `cardFsktmPreview`); manual filter + map test passed on Samsung A55 (`LOG_YUDA.md`) | **PASS (Device)** / Compiled (Espresso) |
| **FR 1.2** | FSKTM 4-dispenser detail sheet & offline 360 room view | Open FSKTM bottom sheet; filter `Block A`/`Block B`; open `Panorama360DialogFragment` offline | Room + Device | Shows 4 units (`3/4 Online`: `fsktm_1`–`3` WORKING, `fsktm_4` MAINTENANCE) and loads offline Pannellum WebView | Seeded counts asserted in `RoomDispenserDaoTest` (compiled); pop-up, Block filters & Airplane-mode 360 view passed on Samsung A55 (`LOG_YUDA.md`) | **PASS (Device)** / Compiled (Room) |
| **FR 1.3** | Live per-dispenser bottles saved counter & verification timestamp | Call `incrementBottlesAndVerify("fsktm_1", 2, ts)` in `RoomDispenserDaoTest` | Room (`androidTest`) | `fsktm_1` increments `382 → 384`, updates `lastVerifiedAt`; other units unchanged | Compiled cleanly; awaiting authorized AVD/device run for live DB log | **Compiled (Run on AVD)** |
| **FR 1.4** | Submit new dispenser pin with mandatory verification photo | Toggle `Add Dispenser` in `ReportFragment`; attempt submit without photo, then with photo + draggable pin | Manual + Unit | Blocks submission without photo; saves `PENDING`, `isSynced = false` request when photo attached | Enforced in `ReportRules.dispenserProblem` and `DefaultDispenserRepository`; live end-to-end UI check pending on device | **Pending Manual** |
| **FR 2.1** | Crowdsourced fault report with draggable pin & 5 fault chips | Select pin, block/floor, fault category chip, description; tap `Send to UM Helpdesk` | Espresso + Manual | Creates `ReportTicketEntity` (`status = "SUBMITTED"`, `isSynced = false`) and updates tracker | `MainFlowEspressoTest` navigates to `reportFragment` (`toggleReportMode` check, compiled); full submit flow pending live device run | **Pending Manual** |
| **FR 2.2** | 5-meter Haversine duplicate merge increments `priorityCount` | `DuplicateMergeTest` (9 tests: `0 m`, `2.2 m`, `4.89 m`, `5.11 m`, `20 m`, `880 m`, same dispenser+category drift, resolved ticket, null/zero coords) | JUnit 4 (JVM) | `<= 5.0 m` (or same unit+category) merges & escalates to `URGENT` at count ≥ 3; `> 5.0 m` or `RESOLVED` stays separate | **9/9 PASS** (`0` failures, `0.004 s`) | **PASS** |
| **FR 2.3** | Helpdesk status tracker & ticket status notification hook | Progress ticket `SUBMITTED → ASSIGNED → RESOLVED`; observe `layoutHelpdeskTracker` and local notification | Manual + Live FCM | Tracker highlights active stage; status updates trigger notification | Local Room hook implemented (`AirdropMessagingService.showLocalTicketStatusNotification`); live FCM requires real `google-services.json` | **Pending Live Config** |
| **FR 3.1** | EN/BM AI complaint clustering & daily maintenance summary | `AiSummaryEvalTest` with 20 bilingual FSKTM complaints (10 EN + 10 BM) | JUnit 4 (JVM) | Collapses raw tickets into top ≤ 5 `dispenser::topic` clusters; excludes `RESOLVED`; prints summary | **3/3 test methods PASS**; 20 tickets clustered into 13 clusters (`fsktm_1` Leaking Pipe = 4 reports). Topic **20/20 (100.0%)**, Empty **20/20 (100.0%)** | **PASS (Fallback)** |
| **FR 3.2** | AI urgency tagging (`URGENT`/`MODERATE`/`LOW`) & error handling | `AiSummaryEvalTest` urgency evaluation + empty-list test; check fallback without API key | JUnit 4 (JVM) | Accurate urgency tagging; graceful fallback with zero crashes when key blank or offline | Urgency **19/20 (95.0%)**, overall **98.3%**. 1 miss (`M07/BM`: `"menitis"` overridden by `"leak"` in category). Live Gemini REST test pending real key | **PASS (Fallback)** / Pending Live Key |
| **FR 3.3** | Optional AI bottle volume estimation & offline fallback | `ImpactMathAndCooldownTest.aiBottleResultAgreesWithImpactCalculator` + `AiSummaryEvalTest.offlineBottleFallbackReturnsSafeDefaults` | JUnit 4 (JVM) | Snaps estimates to `250/500/1000 ml`, computes matching CO₂/RM, safely falls back to `500 ml` offline | **PASS** (`300→250 ml`, `500→500 ml`, `1000→1000 ml`; offline fallback returns `500 ml`, `usedFallback = true`). Live Gemini vision test pending key | **PASS (Fallback)** / Pending Live Key |
| **FR 4.1** | 1-tap refill check-in (`250/500/1000 ml`) & anti-spam cooldown | `ImpactMathAndCooldownTest`: bottle equivalents + 10-min cooldown boundary (`0`, `1 s`, `9m59s`, `10m00s`, `15m`) | JUnit 4 (JVM) | `250/500 ml → 1`, `1000 ml → 2`; blocks repeat `< 10 min`, allows `≥ 10 min` | **PASS** (cross-verified across `ImpactCalculator` and `DefaultCheckInRepository`) | **PASS** |
| **FR 4.2** | Sustainability impact math (CO₂, RM saved, streak days) | `ImpactMathAndCooldownTest`: `0.082 kg/bottle`, `RM 2.00/bottle`, FSKTM `1,240`-bottle total, streaks with yesterday/gap | JUnit 4 (JVM) | `48 → 3.936 kg / RM 96`; `1,240 → 101.68 kg / RM 2,480`; streak stays alive from yesterday, resets on gap | **6/6 PASS** (`0` failures, `0.011 s`) | **PASS** |
| **FR 4.3** | Personal vs. FSKTM scope toggle, badges & faculty leaderboard | Open `ImpactFragment`; switch `Personal`/`FSKTM` and tabs (`Refill Log`, `Badges`, `Leaderboard`) | Espresso + Manual | Scope updates hero KPIs; tabs swap RecyclerView adapters without crashing | `MainFlowEspressoTest` verifies `impactFragment` opens & shows `tvHeroBottlesSaved` (compiled); full tab toggle check pending device run | **Compiled (Run on AVD)** |
| **FR 5.1** | Admin assigns technician & approves/rejects pending dispenser pins | Switch to Admin role; run `btnAssignTech` and `btnApprovePin`/`btnRejectPin` | Espresso + Manual | Updates ticket to `ASSIGNED`; approving promotes request to live `um_<id>` dispenser | `MainFlowEspressoTest` verifies `adminDashboardFragment` opens & shows `cardAiSummary` (compiled); action dialog check pending device run | **Compiled (Run on AVD)** |
| **FR 5.2** | Mandatory post-repair photo + resolution note before closing ticket | Open `btnResolveWithPhoto`; test blank note / missing photo vs. both attached | Manual + Unit Rule | `Mark Resolved` stays disabled and repo rejects closing until both photo & note exist | Guarded in both `AdminDashboardFragment.updateResolveButtonState` and `DefaultTicketRepository.resolveTicket`; device test pending | **Pending Manual** |
| **FR 5.3** | Admin dashboard KPIs (open tickets, avg fix time, pending pins) | Observe `tvOpenTicketsCount`, `tvAvgFixTime`, `tvPendingPinsCount` + `switchDemoAdminRole` | Espresso + Manual | Displays live counts and toggles Student Preview vs. JPPHB Admin mode cleanly | View wiring verified in `AdminDashboardFragment` & `MainFlowEspressoTest` (compiled); live KPI verification pending device run | **Compiled (Run on AVD)** |
| **NFR 1** | Local query / cache load latency **≤ 2,500 ms** | `RoomDispenserDaoTest.roomQueryLatencyMeetsNfr1Threshold`: 1 read + 300 mixed Room queries (`getAllDispensersSync`, `getDispenserByIdSync`, `getOpenTickets`) | Room Benchmark (`androidTest`) | Single read and 300-query batch both `< 2,500 ms`; logs exact `ms` under tag `AirdropBenchmark` | Compiled cleanly (`assembleDebugAndroidTest` passed); **not yet executed on authorized AVD** — run command below and paste `AirdropBenchmark` ms here | **Compiled (Run on AVD)** |
| **NFR 2** | Offline cache + auto-sync queued drafts within **≤ 5 s** (zero data loss) | `OfflineQueueLogicTest` (5 JVM tests) + `RoomDispenserDaoTest.offlineTicketQueuePersistsAndTransitionsToSynced` | JUnit 4 + Room + Device | New rows default `isSynced = false`, persist all fields across transient failure, transition to `true` after sync | **5/5 JVM unit tests PASS** (`0.002 s`); Room persistence test compiled; live Airplane-mode reconnection timing (`≤ 5 s`) requires real Firebase config | **PASS (Queue Logic)** / Pending Live Sync |

---

## AI Evaluation Detail (`AiSummaryEvalTest` — Report Section 5b)

Evaluated `LocalFallbackSummarizer` on **20 realistic FSKTM complaints** (10 English + 10 Bahasa Melayu) covering `Leaking Pipe`, `Empty / No Water`, `Low Pressure`, `Water Temperature`, `Hygiene / Filter`, `Hardware / Power Fault`, and `Minor Issue`:

- **Topic Accuracy:** `20/20` (`100.0%`)
- **Urgency Accuracy:** `19/20` (`95.0%`)
- **Empty / No-Water Detection:** `20/20` (`100.0%`)
- **Overall Combined Accuracy:** **`98.3%`** (`59/60` labels)
- **Clustering Output:** `20 open tickets grouped into 13 issue clusters (14 urgent, 4 empty). Prioritize FSKTM Block A, Level 1 for leaking pipe (4 reports). Next: inspect FSKTM Block A, Level 2 (Empty / No Water).`

**Honest Edge-Case Findings (for Report Section 5b / 6b):**
1. **`M07/BM` (`"Air menitis tanpa henti dari paip foyer"`):** Predicted `URGENT` (expected `MODERATE`) because the generic ticket category `"Leaking Pipe"` contains `"leak"`, overriding the milder BM keyword `"menitis"` (dripping).
2. **`M08/BM` (`"Air dah habis dekat MM2 lepas waktu makan tengah hari"`):** Classified `URGENT` only because the selected category `"No Water"` contains `"no water"` — `"habis"` is present in `EMPTY_KEYWORDS` but missing from `URGENT_KEYWORDS`, so a miscategorized `"Air dah habis"` ticket would drop to `LOW`.

---

## QA Findings & Integration Notes (No Forbidden Files Modified)

- **Cross-module bug flagged (`ui/map/MapFragment.java`):** `CheckInHelper.listen(this)` is called in `ImpactFragment.onViewCreated`, not yet in `MapFragment.onViewCreated` — check-ins triggered from the 360° dialog opened from the Map screen will only persist after visiting the Impact tab until that one line is added on `main`.
- **How to run the compiled `androidTest` suite & capture NFR 1 `ms`:**
  1. Start `Pixel_9a` or `Medium_Phone_API_37.0` inside Android Studio Device Manager (or plug in an Android phone with USB debugging allowed).
  2. Run: `.\gradlew.bat connectedDebugAndroidTest`
  3. Capture measured NFR 1/2 logs: `adb logcat -d -s AirdropBenchmark:I` and paste the exact milliseconds into the `NFR 1` and `NFR 2` rows above before recording the Video Presentation (Sun, Jan 3, 2027).
