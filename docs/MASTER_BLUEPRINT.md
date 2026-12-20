# Airdrop Master Blueprint (WIA2007 Group 7)

**Status (Dec 17, 2026):** UI drafted in Google Stitch (`6` screens). Phase 2 coding begins now. Target code freeze is **Dec 28, 2026**. Video presentation is due **Sun, Jan 3, 2027 (12:00 PM)** (`17` days left). Final report is due **Sun, Jan 10, 2027 (12:00 PM)** (`24` days left).

---

## 1. Project Identity, Specs, and Design System

- **App Name:** Airdrop (Smart Campus Water Refill and Maintenance App for Universiti Malaya)
- **Target SDG:** SDG 6 (Targets `6.b` and `6.5`), with Module 4 supporting SDG `13.3`
- **Pilot Scope:** Full Universiti Malaya OSMDroid campus map with **FSKTM (`4` verified dispensers)** as the detailed pilot zone
- **Android Package & SDK:**
  - `applicationId`: `my.edu.um.fsktm.airdrop`
  - Language: **Java 17** (`compileSdk 35`, `minSdk 26`, `targetSdk 35`)
  - Architecture: Single-Activity (`MainActivity`) + `BottomNavigationView` + `Navigation Component` + **MVVM** (`Fragment` + `ViewModel` + `LiveData` + `ViewBinding`)
- **UI Theme (extracted from `stitch_airdrop_campus_water_tracker.zip`):**
  - Primary Blue: `#0060A9`
  - Sky Gradient: `#4DA3FF` to `#A8D5FF` fading into `#FFFFFF`
  - Deep Navy (FAB / Admin accent): `#001C38` and `#003866`
  - Canvas Background: `#F6F9FC`, Card Surface: `#FFFFFF` (`22dp` corner radius)
  - Text Primary: `#0F172A`, Text Muted: `#64748B`
  - Status Pills: Working `#15803D`, Maintenance `#B45309`, Empty / Urgent `#B91C1C`

---

## 2. Wave 0 and Wave 1 Swarm Execution Model

Every teammate runs their assigned prompt on an **isolated feature branch** after **Wave 0** lands on `main`. No two members edit the same package or XML folder.

```mermaid
flowchart LR
    W0["Wave 0 on main: Gradle Java Scaffold, Contracts, Seeds, Stitch HTML"] --> B1["feat/ui-stitch-layouts (Zareef)"]
    W0 --> B2["feat/data-room-firebase (Aulia)"]
    W0 --> B3["feat/map-fsktm-360 (Yuda)"]
    W0 --> B4["feat/report-impact (Oakar)"]
    W0 --> B5["feat/ai-admin-auth (Faeyza)"]
    W0 --> B6["feat/tests-qa-docs (Kang Shi)"]
    B1 --> M1["Merge 1: UI + Data to main"]
    B2 --> M1
    M1 --> M2["Merge 2: Map, Report, Impact, AI/Admin to main"]
    B3 --> M2
    B4 --> M2
    B5 --> M2
    M2 --> M3["Merge 3: Tests & NFR Benchmarks to main"]
    B6 --> M3
    M3 --> QA["Dec 28 Code Freeze & UAT"]
```

**Public Repo Secret Guardrail:** `ejafee/airdrop` is a **public** repository. `.gitignore` strictly excludes `local.properties` (where `GEMINI_API_KEY` lives) and `app/google-services.json`. Wave 0 provides `.example` templates and a **Mock/Room fallback mode** so every teammate compiles and runs the app immediately even before dropping in real keys.

---

## 3. Repository Layout & Strict File Ownership

Wave 0 creates this exact structure on `main`:

```text
airdrop/
├── design/stitch/                        # Extracted 6 Stitch HTML screens (read-only ref for all)
├── docs/
│   ├── MASTER_BLUEPRINT.md               # This contract
│   ├── AI_USAGE_LOG.md                   # Kang Shi maintains (Appendix 2b template)
│   └── TESTING_MATRIX.md                 # Kang Shi owns (FR/NFR pass/fail evidence)
├── .gitignore                            # Blocks local.properties & app/google-services.json
├── local.properties.example              # Template for GEMINI_API_KEY
└── app/
    ├── google-services.json.example      # Template for Firebase config
    ├── build.gradle                      # Wave 0 locked dependencies
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml       # Wave 0 (Internet, Camera, Fine/Coarse GPS permissions)
        │   ├── assets/
        │   │   ├── seed_dispensers.json  # Wave 0 (FSKTM 4 units + UM campus seeds)
        │   │   └── panoramas/            # Wave 0 (Pannellum viewer HTML/JS + 4 placeholder JPGs)
        │   ├── java/my/edu/um/fsktm/airdrop/
        │   │   ├── AirdropApp.java       # Wave 0 (Service locator / Room + Repo initialization)
        │   │   ├── MainActivity.java     # Wave 0 (Single-activity host + 4-tab pill nav + auth gate)
        │   │   ├── model/                # Wave 0 LOCKED POJOs/Entities
        │   │   ├── data/
        │   │   │   ├── local/            # OWNED BY AULIA (Room DB + DAOs)
        │   │   │   ├── remote/           # OWNED BY AULIA (Firestore, Storage, FCM helpers)
        │   │   │   └── repository/       # Wave 0 interfaces; AULIA owns implementations
        │   │   ├── sync/                 # OWNED BY AULIA (WorkManager offline sync + NetworkMonitor)
        │   │   ├── ai/                   # OWNED BY FAEYZA (GeminiApiClient + NlpSummarizer + BottleScanner)
        │   │   └── ui/
        │   │       ├── auth/             # OWNED BY FAEYZA (LoginFragment + Student/Admin demo switch)
        │   │       ├── map/              # OWNED BY YUDA (MapFragment, FsktmDetailSheet, Panorama360Dialog)
        │   │       ├── report/           # OWNED BY OAKAR (ReportFragment, DraggablePinHelper, HelpdeskTracker)
        │   │       ├── impact/           # OWNED BY OAKAR (ImpactFragment, RefillCheckInDialog, Leaderboard)
        │   │       └── admin/            # OWNED BY FAEYZA (AdminDashboardFragment, TicketQueue, PinReview)
        │   └── res/                      # OWNED BY ZAREEF (layouts, colors, themes, drawables, nav_graph)
        ├── test/                         # OWNED BY KANG SHI (JUnit 4 unit & business-logic tests)
        └── androidTest/                  # OWNED BY KANG SHI (Espresso UI & Room/Sync instrumentation tests)
```

---

## 4. Shared Data Schema (Room + Cloud Firestore)

Wave 0 locks these 5 models in `model/`. No Wave 1 member may rename fields.

### 4.1 `DispenserEntity` (`@Entity(tableName = "dispensers")` / Firestore `dispensers`)
- `String id` (`@PrimaryKey`, e.g., `"fsktm_1"`, `"eng_1"`)
- `String name` (e.g., `"Unit #1 (Near DK1 & MM3 Stairs)"`)
- `String faculty` (`"FSKTM"`, `"Engineering"`, `"Main Library"`, `"DTC"`, `"Science"`)
- `String block` (`"Block A"`, `"Block B"`, etc.)
- `String floor` (`"Level 1"`, `"Level 2"`, `"Ground"`)
- `String landmarkNote` (e.g., `"Near DK1 & MM3 Stairs"`)
- `double latitude`, `double longitude`
- `String status` (`"WORKING"`, `"EMPTY"`, `"MAINTENANCE"`)
- `boolean hasCold`, `boolean hasHot`, `boolean hasAmbient`
- `int bottlesSavedCount` (live per-dispenser counter for FR 1.3)
- `long lastVerifiedAt` (epoch millis for Community Verification Timestamp)
- `String panoramaAssetOrUrl` (e.g., `"assets/panoramas/fsktm_1.jpg"` or Firebase Storage URL)
- `boolean isPilotVerified` (`true` for the 4 FSKTM units)

**Wave 0 FSKTM Seed Units (must exist on first launch):**
1. `fsktm_1`: Block A, Level 1, Near DK1 & MM3 Stairs (`WORKING`, Cold/Hot/Ambient)
2. `fsktm_2`: Block A, Level 2, Outside Computer Lab MM2 (`WORKING`, Cold/Ambient)
3. `fsktm_3`: Block B, Level 1, Foyer Walkway (`WORKING`, Cold/Hot/Ambient)
4. `fsktm_4`: Block B, Level 2, Lecturer Wing (`MAINTENANCE`, Cold/Ambient)
*(Plus 3 campus-wide UM pins: Engineering Block C, Main Library, DTC so Screen 1 shows the whole UM map.)*

### 4.2 `ReportTicketEntity` (`@Entity(tableName = "report_tickets")` / Firestore `report_tickets`)
- `String id` (`@PrimaryKey`, e.g., `"UM-4092"`)
- `String dispenserId` (nullable if general campus fault)
- `String faculty`, `String blockFloor`
- `double latitude`, `double longitude` (from GPS or draggable pin)
- `String category` (`"Leaking Pipe"`, `"Low Pressure"`, `"Foul Odor"`, `"Expired Filter"`, `"No Water"`)
- `String description`
- `String status` (`"SUBMITTED"`, `"ASSIGNED"`, `"RESOLVED"`)
- `int priorityCount` (starts at `1`, incremented by FR 2.2 5m duplicate merge)
- `String urgencyLevel` (`"URGENT"`, `"MODERATE"`, `"LOW"`)
- `String assignedTechName` (nullable)
- `String postRepairPhotoUrl` (nullable; required by FR 5.2 before closing)
- `String resolutionNote` (nullable)
- `String reporterUserId`
- `long createdAt`, `long updatedAt`
- `boolean isSynced` (Room flag for NFR 2 offline sync queue)

### 4.3 `DispenserRequestEntity` (`@Entity(tableName = "dispenser_requests")` / Firestore `dispenser_requests`)
- `String id` (`@PrimaryKey`)
- `String faculty`, `String blockFloor`
- `double latitude`, `double longitude` (manually adjusted map pin)
- `boolean hasCold`, `boolean hasHot`, `boolean hasAmbient`
- `String verificationPhotoUrl` (mandatory for FR 1.4; local URI cached until synced)
- `String optionalPanoramaUrl` (nullable)
- `String reviewStatus` (`"PENDING"`, `"APPROVED"`, `"REJECTED"`)
- `String submittedByName`
- `long createdAt`
- `boolean isSynced`

### 4.4 `CheckInEntity` (`@Entity(tableName = "check_ins")` / Firestore `check_ins`)
- `String id` (`@PrimaryKey`)
- `String dispenserId`, `String dispenserName`, `String faculty`
- `String userId`
- `int volumeMl` (`250`, `500`, or `1000`)
- `int bottlesEquivalent` (`1` for `250/500ml`, `2` for `1000ml`)
- `double co2SavedKg` (`bottlesEquivalent * 0.082`)
- `double moneySavedRm` (`bottlesEquivalent * 2.00`)
- `boolean usedAiScanner`
- `long createdAt`
- `boolean isSynced`

### 4.5 `UserProfileEntity` (`@Entity(tableName = "user_profiles")` / Firestore `users`)
- `String uid` (`@PrimaryKey`)
- `String displayName`, `String email`, `String faculty`
- `String role` (`"STUDENT"`, `"ADMIN"`)
- `int totalBottlesSaved`, `double totalCo2Kg`, `double totalMoneyRm`, `int streakDays`

---

## 5. Shared Java Repository & Service Contracts

Wave 0 defines these interfaces in `data/repository/` and `ai/` so every UI branch compiles independently:

```java
public interface DispenserRepository {
    LiveData<List<DispenserEntity>> getAllDispensers();
    LiveData<List<DispenserEntity>> getFsktmDispensers();
    LiveData<DispenserEntity> getDispenserById(String id);
    void submitNewDispenserRequest(DispenserRequestEntity request, String localPhotoPath, Callback<Void> cb);
    LiveData<List<DispenserRequestEntity>> getPendingDispenserRequests();
    void reviewDispenserRequest(String requestId, boolean approve, Callback<Void> cb);
}

public interface TicketRepository {
    LiveData<List<ReportTicketEntity>> getAllTickets();
    void submitOrMergeTicket(ReportTicketEntity ticket, Callback<MergeResult> cb); // 5m radius merge (FR 2.2)
    void assignTechnician(String ticketId, String techName, Callback<Void> cb);   // FR 5.1
    void resolveTicket(String ticketId, String localPhotoPath, String note, Callback<Void> cb); // FR 5.2
}

public interface CheckInRepository {
    LiveData<List<CheckInEntity>> getUserCheckIns(String userId);
    LiveData<List<UserProfileEntity>> getFacultyLeaderboard();
    void logRefillCheckIn(CheckInEntity checkIn, double userLat, double userLng, Callback<Void> cb); // Cooldown + FR 1.3 update
}

public interface AuthRepository {
    LiveData<UserProfileEntity> getCurrentUser();
    void signIn(String email, String password, Callback<UserProfileEntity> cb);
    void register(String name, String email, String password, String faculty, Callback<UserProfileEntity> cb);
    void toggleDemoAdminMode(boolean isAdmin); // Instant demo switch for Video Presentation
    void signOut();
}

public interface AiService {
    void summarizeTickets(List<ReportTicketEntity> openTickets, Callback<AiSummaryResult> cb); // FR 3.1 & FR 3.2
    void estimateBottleFromImage(byte[] jpegBytes, Callback<BottleScanResult> cb);             // FR 3.3 optional
}
```

---

## 6. UI View ID Contract (Stitch HTML to Android XML)

**Yes for Zareef:** Wave 0 extracts all 6 Stitch `code.html` files into `design/stitch/` in the GitHub repo (and you can share the zip too so he can open the HTML screens in Chrome). His AI reads the exact CSS tokens and maps them to Material Design 3 XML using these **mandatory View IDs** so Yuda, Oakar, and Faeyza's ViewBinding code works cleanly:

| Screen (Stitch HTML) | Android XML Layout | Host Class & Owner | Mandatory View IDs |
| --- | --- | --- | --- |
| `1._um_campus_map_dashboard/code.html` | `fragment_map.xml` | `MapFragment` (Yuda) | `osmdroidMapView`, `chipGroupFilters`, `chipAllUm`, `chipFsktm`, `chipCold`, `chipHot`, `chipAmbient`, `cardFsktmPreview`, `btnOpenFsktmDetail`, `tvPreviewBottles`, `tvPreviewVerified` |
| `2._fsktm_4_dispenser_detail/code.html` | `bottom_sheet_fsktm_detail.xml` | `FsktmDetailBottomSheet` (Yuda) | `btnCloseSheet`, `tvOnlineStatusPill`, `chipBlockA`, `chipBlockB`, `recyclerFsktmUnits`, `btnOpen360View`, `tvUnitTitle`, `tvUnitStatus`, `tvUnitWaterTypes`, `tvUnitBottlesSaved`, `tvUnitLastVerified`, `btnCheckInRefill`, `btnReportIssue` |
| `3._360_room_view_check_in/code.html` | `dialog_360_checkin.xml` | `Panorama360Dialog` (Yuda) + `CheckInHelper` (Oakar) | `webView360`, `tvRoomLandmark`, `chip250ml`, `chip500ml`, `chip1L`, `btnScanBottleAi`, `tvScanEstimateResult`, `btnConfirmCheckIn` |
| `4._impact_sustainability_tracker/code.html` | `fragment_impact.xml` | `ImpactFragment` (Oakar) | `toggleScope` (`btnPersonal`, `btnFsktm`), `tvHeroBottlesSaved`, `tvCo2Saved`, `tvMoneySaved`, `tvStreakDays`, `tabLayoutImpact`, `recyclerImpactContent`, `fabQuickCheckIn` |
| `5._report_issue_add_dispenser/code.html` | `fragment_report.xml` | `ReportFragment` (Oakar) | `toggleReportMode` (`btnModeFault`, `btnModeAddDispenser`), `osmdroidPinPicker`, `spinnerFaculty`, `etBlockFloor`, `chipGroupFaultCategory`, `etDescription`, `btnUploadVerifyPhoto`, `ivVerifyPhotoPreview`, `layoutHelpdeskTracker`, `btnSubmitReport` |
| `6._admin_jpphb_dashboard/code.html` | `fragment_admin.xml` | `AdminDashboardFragment` (Faeyza) | `cardAiSummary`, `tvAiSummaryBody`, `btnRefreshAiSummary`, `tvOpenTicketsCount`, `tvAvgFixTime`, `tvPendingPinsCount`, `recyclerRepairTickets`, `recyclerPendingPins`, `switchDemoAdminRole` |
| Auth + Nav Chrome | `activity_main.xml`, `fragment_login.xml` | `MainActivity` (Wave 0) + `LoginFragment` (Faeyza) | `navHostFragment`, `bottomNavView`, `etEmail`, `etPassword`, `btnSignIn`, `btnRegister`, `btnDemoStudent`, `btnDemoAdmin` |

---

## 7. Six-Member Role-Aligned Swarm Split

| Member | Role | Branch | Assigned Modules & FR/NFRs | Owned Files / Folders | Forbidden to Edit |
| --- | --- | --- | --- | --- | --- |
| **Zareef** (`24206189`) | Frontend Developer | `feat/ui-stitch-layouts` | Visual fidelity to all 6 Stitch screens, Material 3 palette, accessible touch targets & contrast (Video Criterion 3) | `res/layout/*`, `res/values/*`, `res/drawable/*`, `res/navigation/nav_graph.xml` | `java/**`, `build.gradle`, `assets/` |
| **Aulia** (`24222534`) | Backend & Database Developer | `feat/data-room-firebase` | **NFR 1** (query/cache speed), **NFR 2** (Room offline cache + <= 5s WorkManager auto-sync), Firestore + Storage + FCM | `data/local/*`, `data/remote/*`, `data/repository/*`, `sync/*` | `ui/**`, `ai/**`, `res/layout/**` |
| **Yuda** (`24212069`) | Software Architect | `feat/map-fsktm-360` | **Module 1 (`FR 1.1`, `FR 1.2`, `FR 1.3`, `FR 1.4` map entry)**: OSMDroid UM map, offline tiles, FSKTM 4-unit window, WebView + Pannellum 360 viewer | `ui/map/*`, `assets/panoramas/*` (wiring) | `data/**`, `ai/**`, `ui/admin/**`, `res/values/**` |
| **Oakar** (`24209805`) | System Developer | `feat/report-impact` | **Module 2 (`FR 2.1`, `FR 2.2`, `FR 2.3`)** & **Module 4 (`FR 4.1`, `FR 4.2`, `FR 4.3`)**: Draggable pin report, 5m merge trigger, Helpdesk tracker, 1-tap check-in, Impact & Leaderboard | `ui/report/*`, `ui/impact/*` | `data/**`, `ai/**`, `ui/map/*`, `ui/admin/*` |
| **Faeyza** (`24226508`) | Group Leader & PM + AI/Admin Lead | `feat/ai-admin-auth` | **Module 3 (`FR 3.1`, `FR 3.2`, `FR 3.3`)** & **Module 5 (`FR 5.1`, `FR 5.2`, `FR 5.3`)**: Gemini REST NLP summarizer & optional bottle scan, Admin ticket/pin approval, Login + Demo role switch | `ai/*`, `ui/admin/*`, `ui/auth/*` | `data/local/**`, `ui/map/*`, `ui/report/*` |
| **Kang Shi** (`25005517`) | Tester & Documentation | `feat/tests-qa-docs` | JUnit 4 unit tests (merge logic, CO2/RM math, cooldowns), Espresso UI tests, **NFR 1 (<= 2.5s)** & **NFR 2 (<= 5s)** benchmark tests, `TESTING_MATRIX.md`, Appendix 2(b) | `src/test/**`, `src/androidTest/**`, `docs/TESTING_MATRIX.md`, `docs/AI_USAGE_LOG.md` | `src/main/java/**`, `res/**` |

**Note on AI Usage Log & Commit Proof:** Every member must push at least `3` to `5` clean commits on their own `feat/*` branch (following Conventional Commits such as `feat(map): add FSKTM 4-unit detail sheet`) and log their AI prompts + verification steps in `docs/AI_USAGE_LOG.md`.

---

## 8. Five-Minute Firebase & Gemini Setup Guide (Faeyza or Aulia)

Do this **once**, then share `google-services.json` and the `GEMINI_API_KEY` line over WhatsApp/Discord (never commit them to `ejafee/airdrop`):

1. **Create Firebase Project (`~2 min`):**
   - Open [Firebase Console](https://console.firebase.google.com/) and create project `Airdrop-WIA2007`.
   - Click **Add Android app**, set package name to `my.edu.um.fsktm.airdrop`.
   - Download `google-services.json` and place it at `airdrop/app/google-services.json` (gitignored).
2. **Enable 4 Firebase Services (`~2 min`):**
   - **Authentication:** Enable `Email/Password` sign-in. Create 2 test accounts: `student@siswa.um.edu.my` (`role: STUDENT`) and `jpphb@um.edu.my` (`role: ADMIN`).
   - **Cloud Firestore:** Create database in `asia-southeast1` (Singapore). Start in test mode during Phase 2, then lock down rules before Jan 3.
   - **Firebase Storage:** Enable default bucket for `verification_photos/` and `post_repair_photos/`.
   - **Cloud Messaging (FCM):** Enabled automatically with the Android app registration.
3. **Create Gemini API Key (`~1 min`):**
   - Open [Google AI Studio](https://aistudio.google.com/) and click **Create API key**.
   - Open `local.properties` in the project root (gitignored) and add:
     `GEMINI_API_KEY=your_actual_key_here`
   - `build.gradle` exposes this via `BuildConfig.GEMINI_API_KEY` so the key never enters source control.

---

## 9. Teammate Pre-Flight Onboarding Checklist (Before Running Any AI Prompt)

Every teammate must complete these 6 checks **before** pasting their prompt into Cursor, Claude Code, Antigravity, or ChatGPT:

1. **Accept GitHub Collaborator Invite:** Check email for the `ejafee/airdrop` invite and click **Accept**. Verify status at `https://github.com/ejafee/airdrop`. (Current status on Dec 17: `ejafee` and `sookangshi-sketch` accepted; `YudaSK`, `RORRE-ERROR`/Oakar, and Aulia pending; Zareef still needs an invite.)
2. **Install Core Tools:**
   - **Android Studio** (Ladybug or newer) with **JDK 17** and Android SDK 35.
   - **Git** (`git --version`) and **GitHub Desktop** or **GitHub CLI** (`gh auth status`) signed into your own GitHub account.
3. **Verify Git Identity (Required for Report Section 7 Commit Logs):**
   ```bash
   git config --global user.name "Your Full Name"
   git config --global user.email "your-github-email@gmail.com"
   ```
4. **Clone & Verify Wave 0 Compiles First:**
   ```bash
   git clone https://github.com/ejafee/airdrop.git
   cd airdrop
   copy local.properties.example local.properties
   copy app\google-services.json.example app\google-services.json
   ```
   *(Replace the two copied `.example` files with the real `local.properties` key and `google-services.json` from Faeyza/Aulia when ready; the app still compiles and runs in local Room/mock fallback mode without them.)*
   Run `./gradlew assembleDebug` (or `gradlew.bat assembleDebug` on Windows) and confirm `BUILD SUCCESSFUL`.
5. **Switch to Your Assigned Branch:**
   ```bash
   git checkout -b feat/your-branch-name
   ```
6. **Follow UM Level 2 AI Policy (Appendix 2b):**
   - Never let your AI edit files outside your **Owned Files** column.
   - Run `./gradlew testDebugUnitTest` (or `assembleDebug`) after your AI edits, read the diff (`git diff`), and paste your prompt + what you fixed/verified into `docs/AI_USAGE_LOG.md` before pushing (`git push -u origin feat/your-branch-name`).
