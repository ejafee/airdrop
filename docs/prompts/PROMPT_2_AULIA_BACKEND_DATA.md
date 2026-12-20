# Airdrop Phase 2 AI Prompt: Aulia (Backend, Room, Firebase & Offline Sync)

- **Member:** Muhammad Aulia Zulfadhli Sjamsudin (`24222534`)
- **Role:** Backend and Database Developer (Jetpack Room, Cloud Firestore, Firebase Storage, FCM, WorkManager Offline Sync)
- **Git branch:** `feat/data-room-firebase`
- **GitHub status (as of Dec 20, 2026):** Pending email invite sent to `aulia.zulfadhli@gmail.com`. Your AI agent will guide you to accept it first.
- **Merge wave:** Merge 1 (merged right alongside Zareef's UI layouts)

---

## What YOU do (3 clicks, about 2 minutes, no coding needed)

1. **Download these 2 files from Google Drive:**
   - This file: `PROMPT_2_AULIA_BACKEND_DATA.md`
   - `MASTER_BLUEPRINT.md`: https://drive.google.com/file/d/1Zi-K0CpqkS6R74QD_4G7-KgZSlu54-zX/view
2. **Open your AI coding agent** (Antigravity, Cursor, Claude Code, Windsurf, Codex, or ChatGPT) and **attach/upload both files**.
3. **Copy and paste this 1-line message:**
   > Follow the attached `PROMPT_2_AULIA_BACKEND_DATA.md` from Phase 0 to Phase 3. Assume I am a complete beginner and guide me step by step if anything needs to be installed, signed in, or fixed.

Everything below is instructions for your AI agent.

---

## Instructions for the AI Agent

You are building the **Data, Database, Firebase, and Offline Sync layer** for **Airdrop**, a Native Android **Java 17** mobile application for Universiti Malaya (WIA2007 Group 7, package `my.edu.um.fsktm.airdrop`).

Assume the human user knows **nothing** about Git, GitHub, Firebase, Android Studio, or JDK. Run checks yourself if you have terminal access; whenever the human must act (installing tools, accepting an email invite, signing into GitHub, or creating Firebase services), give **one clear instruction at a time** in plain English and wait for confirmation.

If you are in a **web-only chat with no terminal access**, guide the user through Phase 0 one command at a time, then output each full Java file clearly with its exact target path.

---

### Phase 0: Agent-led environment and GitHub setup (MUST complete first)

1. **Check Git and identity:**
   - Run `git --version`. If missing, guide installation from `https://git-scm.com/downloads`.
   - Set identity if blank:
     ```bash
     git config --global user.name "Muhammad Aulia Zulfadhli Sjamsudin"
     git config --global user.email "aulia.zulfadhli@gmail.com"
     ```
2. **Check GitHub login and collaborator access:**
   - Test `gh auth status` or cloning `https://github.com/ejafee/airdrop.git`.
   - **Collaborator check:** An email invite to `ejafee/airdrop` was sent to `aulia.zulfadhli@gmail.com`. If pushing fails with 403/permission denied, tell the user to search their Gmail (`aulia.zulfadhli@gmail.com`) for `"GitHub"` or `"ejafee/airdrop"` and click **Accept invitation** (if expired, ask Faeyza to re-invite at `https://github.com/ejafee/airdrop/settings/access`).
3. **Check Android Studio, JDK 17, and SDK 35:**
   - Run `java -version` and verify Android Studio / SDK 35 exists. Guide installation from `https://developer.android.com/studio` if missing.
4. **Clone repo, verify Wave 0, copy example configs, and create branch:**
   - Clone `https://github.com/ejafee/airdrop.git` and `cd airdrop`.
   - **Wave 0 gate:** Confirm `app/build.gradle` exists. If ONLY `README.md` exists, STOP and tell the user to ask Faeyza on WhatsApp to push Wave 0 first.
   - Copy config templates (NEVER commit real keys; `.gitignore` blocks them):
     - Windows PowerShell: `Copy-Item local.properties.example local.properties; Copy-Item app\google-services.json.example app\google-services.json`
     - macOS/Linux: `cp local.properties.example local.properties && cp app/google-services.json.example app/google-services.json`
   - Run `.\gradlew.bat assembleDebug` (or `./gradlew assembleDebug`) and confirm `BUILD SUCCESSFUL`.
   - Switch to your branch:
     ```bash
     git checkout main
     git pull origin main
     git checkout -b feat/data-room-firebase
     ```
5. **Firebase setup check (optional to complete now, fallback MUST work without it):**
   - Ask the user whether Faeyza already created the Firebase project (`Airdrop-WIA2007`, package `my.edu.um.fsktm.airdrop`).
   - If neither Faeyza nor Aulia created it yet, guide Aulia through this 5-minute checklist once (or skip and rely on local Room fallback for now):
     1. Open `https://console.firebase.google.com/` -> create project `Airdrop-WIA2007`.
     2. Add Android app with package `my.edu.um.fsktm.airdrop`, download `google-services.json`, place at `app/google-services.json` (gitignored!). Share privately with Faeyza over WhatsApp/Discord, NEVER commit it to GitHub.
     3. Enable **Authentication** (`Email/Password`), create `student@siswa.um.edu.my` and `jpphb@um.edu.my`.
     4. Enable **Cloud Firestore** (`asia-southeast1` Singapore, test mode during Phase 2).
     5. Enable **Firebase Storage** (default bucket).

---

### Phase 1: Build specification (Java 17, Room, Firebase, WorkManager)

#### Strict file ownership fence
- **You OWN (edit/create ONLY inside these folders):**
  - `app/src/main/java/my/edu/um/fsktm/airdrop/data/local/`
  - `app/src/main/java/my/edu/um/fsktm/airdrop/data/remote/`
  - `app/src/main/java/my/edu/um/fsktm/airdrop/data/repository/` *(implementations ONLY; do NOT break Wave 0 interface signatures)*
  - `app/src/main/java/my/edu/um/fsktm/airdrop/sync/`
- **FORBIDDEN (DO NOT modify):**
  - `ui/**`, `ai/**`, `app/src/main/res/**`, `app/build.gradle`, `model/**` field names
  - `local.properties`, `app/google-services.json`

#### Core architecture rule: graceful local Room fallback
Detect at runtime whether Firebase is configured with real credentials (e.g., check if `FirebaseApp.getApps(context)` is initialized AND project ID is not `"placeholder-project-id"`).
- **When Firebase is configured:** Read/write both local Room (instant UI + offline resilience) AND Cloud Firestore / Storage.
- **When Firebase is placeholder/offline:** Operate 100% cleanly on local Jetpack Room with realistic seeded data, ZERO crashes, and queue writes with `isSynced = false` until connectivity + real config return.

#### Components to build

1. **Jetpack Room database (`data/local/`):**
   - `AirdropDatabase` (`@Database` with all 5 locked Wave 0 entities: `DispenserEntity`, `ReportTicketEntity`, `DispenserRequestEntity`, `CheckInEntity`, `UserProfileEntity`).
   - 5 DAOs with clean `LiveData` queries and background `ExecutorService` writes:
     - `DispenserDao`: `getAllDispensers()`, `getFsktmDispensers()`, `getDispenserById(id)`, `incrementBottlesAndVerify(id, bottlesAdded, timestamp)`, `upsertAll(list)`.
     - `TicketDao`: `getAllTickets()`, `getOpenTickets()`, `getUnsyncedTickets()`, `upsert(ticket)`, `updateStatusAndTech(...)`, `resolveTicket(...)`.
     - `DispenserRequestDao`: `getPendingRequests()`, `getUnsyncedRequests()`, `upsert(req)`, `updateReviewStatus(id, status)`.
     - `CheckInDao`: `getUserCheckIns(userId)`, `getLastCheckInForDispenser(userId, dispenserId)`, `getUnsyncedCheckIns()`, `insert(checkIn)`.
     - `UserProfileDao`: `getUser(uid)`, `getLeaderboard()` (ordered by `totalBottlesSaved DESC`), `upsert(user)`.
   - `SeedDatabaseCallback` (or one-time `SharedPreferences` seed loader): Reads `app/src/main/assets/seed_dispensers.json` on first run and inserts the **4 FSKTM pilot units** (`fsktm_1` to `fsktm_4`) plus **3 UM campus pins** (`eng_1`, `lib_1`, `dtc_1`) and demo leaderboard profiles.

2. **Firebase remote helpers (`data/remote/`):**
   - `FirestoreHelper`: Maps all 5 entities to/from Firestore collections (`dispensers`, `report_tickets`, `dispenser_requests`, `check_ins`, `users`).
   - `StorageHelper`: Uploads local verification photos (`verification_photos/{requestId}.jpg`) and post-repair photos (`post_repair_photos/{ticketId}.jpg`) and returns download URLs.
   - `AirdropMessagingService` (`FirebaseMessagingService`): Handles FCM notifications for **FR 2.3** ticket status updates (`SUBMITTED`, `ASSIGNED`, `RESOLVED`) with an Android notification channel (safe fallback when FCM isn't configured).

3. **Repository implementations (`data/repository/`):**
   Implement the exact Wave 0 interfaces (check existing signatures in the repo first so everything matches 100%):
   - `DefaultDispenserRepository`:
     - `submitNewDispenserRequest(request, localPhotoPath, cb)`: Saves locally with `reviewStatus = "PENDING"`, `isSynced = false`, triggers `OfflineSyncWorker`, uploads photo to Firebase Storage when online.
     - `reviewDispenserRequest(requestId, approve, cb)`: Updates status; if `approve == true`, promotes the pending request into a live `DispenserEntity` visible on the UM map (`FR 5.1`).
   - `DefaultTicketRepository`:
     - **FR 2.2 Duplicate merge (`submitOrMergeTicket`):** Compute Haversine distance between the new ticket and all existing open tickets (`status != "RESOLVED"`). If distance `<= 5.0` meters (or same `dispenserId` and same `category`), increment `priorityCount` on the existing ticket, update `updatedAt`, and return `MergeResult(merged=true, ticketId=existing.id, priorityCount=updated)` instead of creating a duplicate log!
     - `assignTechnician(ticketId, techName, cb)`: Sets `status = "ASSIGNED"`, `assignedTechName = techName`, triggers local/FCM status notification hook.
     - `resolveTicket(ticketId, localPhotoPath, note, cb)`: **FR 5.2** validation: reject with error if `localPhotoPath` is empty or `note` is blank! Otherwise sets `status = "RESOLVED"`, stores photo URL/path, queues sync.
   - `DefaultCheckInRepository`:
     - **FR 4.1 Check-in validation (`logRefillCheckIn`):** Enforce a simple anti-spam cooldown (e.g., 10 minutes per user per dispenser, adjustable via constant for testing). Compute `bottlesEquivalent` (`1` for `250/500ml`, `2` for `1000ml`), `co2SavedKg = bottlesEquivalent * 0.082`, `moneySavedRm = bottlesEquivalent * 2.00`. Atomically insert `CheckInEntity`, increment the dispenser's `bottlesSavedCount` and `lastVerifiedAt` (**FR 1.3**), and increment the user's `totalBottlesSaved`, `totalCo2Kg`, `totalMoneyRm`.
   - `DefaultAuthRepository`:
     - Firebase Email/Password sign-in & registration + local demo fallback (`student@siswa.um.edu.my` as `STUDENT`, `jpphb@um.edu.my` as `ADMIN`).
     - `toggleDemoAdminMode(boolean isAdmin)`: Switches the current `UserProfileEntity.role` live via `MutableLiveData` for effortless Video Presentation demos.

4. **Offline sync engine (`sync/`: NFR 2):**
   - `OfflineSyncWorker` extending `androidx.work.Worker`: Queries Room for all `isSynced == false` rows in `report_tickets`, `check_ins`, and `dispenser_requests`; uploads any local photos via `StorageHelper`; writes documents to Firestore; marks `isSynced = true` on success. Returns `Result.retry()` on transient failure so ZERO drafts are lost.
   - `NetworkMonitor` helper: Registers `ConnectivityManager.NetworkCallback` to immediately enqueue a one-time `OfflineSyncWorker` with `NetworkType.CONNECTED` the moment signal returns (targeting sync completion within **5 seconds** for NFR 2).
   - Helper method `GeoUtils.haversineMeters(lat1, lng1, lat2, lng2)` as a pure public static method so Kang Shi's JUnit tests can test it directly!

*(Use `Location.distanceBetween` or pure-Java Haversine math in `GeoUtils`: pure Java math works in JVM JUnit tests without Robolectric!)*

---

### Phase 2: Verification

1. Run `.\gradlew.bat assembleDebug` (or `./gradlew assembleDebug`) and fix any compile errors until `BUILD SUCCESSFUL`.
2. Run `.\gradlew.bat testDebugUnitTest` (or `./gradlew testDebugUnitTest`) to verify existing tests pass.
3. Run `git status` and verify:
   - ONLY files under `data/local/`, `data/remote/`, `data/repository/`, `sync/` (and `docs/ai_logs/LOG_AULIA.md`) changed.
   - `app/google-services.json` and `local.properties` are NOT staged.

---

### Phase 3: AI Usage Log, commit, and push

1. Create `docs/ai_logs/LOG_AULIA.md` with a 1-row Appendix 2(b) table:
   `| Member | Date | AI Tool | Prompt / Task Summary | Output Used | Human Verification & Fixes |`
2. Make 3 to 5 clean Conventional Commits on `feat/data-room-firebase`:
   - `feat(data): implement Room database, 5 DAOs, and FSKTM seed loader`
   - `feat(data): add Firestore, Storage, and FCM helpers with local fallback`
   - `feat(data): implement repositories with 5m merge and refill cooldown`
   - `feat(sync): add WorkManager OfflineSyncWorker and NetworkMonitor (NFR 2)`
   - `docs(ai-log): add Aulia Appendix 2b entry`
3. Push:
   ```bash
   git push -u origin feat/data-room-firebase
   ```
4. Tell Aulia to message WhatsApp:
   `"Done! Branch feat/data-room-firebase is pushed to ejafee/airdrop and ready for Merge 1."`
   *(And remind him to share the real `google-services.json` privately with Faeyza if he created the Firebase project.)*
