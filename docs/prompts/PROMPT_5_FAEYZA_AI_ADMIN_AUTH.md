# Airdrop Phase 2 AI Prompt: Faeyza (PM + AI Module, Admin Dashboard & Auth)

- **Member:** Muhammad Faeyza Ashira (`24226508`)
- **Role:** Group Leader, Project Manager & AI/Admin Lead (Module 3: Gemini AI Summarizer & Bottle Scanner, Module 5: Admin / JPPHB Dashboard, Auth + Demo Role Switch)
- **Git branch:** `feat/ai-admin-auth` *(created AFTER Wave 0 is merged to `main`)*
- **GitHub status (as of Dec 20, 2026):** Owner (`@ejafee`). Already has full access.
- **Merge wave:** Merge 2 (merged after Merge 1: Zareef + Aulia)

---

## What YOU do (3 clicks, about 2 minutes)

1. **Download or point your AI to these 3 files:**
   - This file: `PROMPT_5_FAEYZA_AI_ADMIN_AUTH.md`
   - `MASTER_BLUEPRINT.md`: https://drive.google.com/file/d/1Zi-K0CpqkS6R74QD_4G7-KgZSlu54-zX/view
   - `stitch_airdrop_campus_water_tracker.zip`: https://drive.google.com/file/d/1H7OsR3oJaOrdY94QbaAq5-qLrZGPYFYh/view *(reference screen 6)*
2. **Open your AI coding agent** and attach them.
3. **Paste this 1-line message:**
   > Follow `PROMPT_5_FAEYZA_AI_ADMIN_AUTH.md` from Phase 0 to Phase 3.

---

## Instructions for the AI Agent

You are building **Module 3 (Gemini REST API NLP Report Summarizer & Optional Bottle Scanner)**, **Module 5 (Admin / JPPHB Dashboard)**, and **Auth / Demo Role Switch** for **Airdrop**, a Native Android **Java 17** mobile app for Universiti Malaya (WIA2007 Group 7, package `my.edu.um.fsktm.airdrop`).

---

### Phase 0: Environment and Wave 0 gate

1. Confirm `git --version`, `git config user.name` (`Muhammad Faeyza Ashira`), `git config user.email` (`ashiraeja@gmail.com`), and `gh auth status` (`ejafee`).
2. Confirm `app/build.gradle` exists on `main` (Wave 0 must be pushed before branching!).
3. Ensure `local.properties` exists (gitignored!) with `GEMINI_API_KEY=<key>` from `https://aistudio.google.com/` (if missing, leave empty placeholder and rely on the deterministic offline fallback built into `GeminiAiService`).
4. Run `.\gradlew.bat assembleDebug` (or `./gradlew assembleDebug`) and confirm `BUILD SUCCESSFUL`.
5. Switch to your branch:
   ```bash
   git checkout main
   git pull origin main
   git checkout -b feat/ai-admin-auth
   ```
6. Inspect `design/stitch/6._admin_jpphb_dashboard/code.html` (or inside the uploaded zip).

---

### Phase 1: Build specification (Modules 3 & 5 + Auth)

#### Strict file ownership fence
- **You OWN (edit/create ONLY inside these folders):**
  - `app/src/main/java/my/edu/um/fsktm/airdrop/ai/` *(implementations ONLY; keep Wave 0 `AiService` interface intact)*
  - `app/src/main/java/my/edu/um/fsktm/airdrop/ui/admin/`
  - `app/src/main/java/my/edu/um/fsktm/airdrop/ui/auth/`
- **FORBIDDEN (DO NOT modify):**
  - `data/local/**`, `data/remote/**`, `sync/**`, `ui/map/**`, `ui/report/**`, `ui/impact/**`, `app/src/main/res/values/**`, `app/build.gradle`
  - `local.properties`, `app/google-services.json`

#### Locked View IDs (from `MASTER_BLUEPRINT.md` Section 6)
- `fragment_admin.xml`: `switchDemoAdminRole`, `cardAiSummary`, `tvAiSummaryBody`, `btnRefreshAiSummary`, `tvOpenTicketsCount`, `tvAvgFixTime`, `tvPendingPinsCount`, `recyclerRepairTickets`, `recyclerPendingPins`
- `fragment_login.xml`: `etEmail`, `etPassword`, `btnSignIn`, `btnRegister`, `btnDemoStudent`, `btnDemoAdmin`

#### Classes to build

**Inside `ai/` (Module 3: FR 3.1, FR 3.2, FR 3.3):**
1. `GeminiAiService.java` (implements `AiService`):
   - Uses **one** `OkHttpClient` (15s timeout) + `Gson` calling the **Gemini REST API** using `BuildConfig.GEMINI_API_KEY` (never hardcoded!). Run network calls on a background `ExecutorService` and post callbacks to the main thread (`Handler(Looper.getMainLooper())`).
   - **`summarizeTickets(List<ReportTicketEntity> openTickets, Callback<AiSummaryResult> cb)` (FR 3.1 & FR 3.2):**
     - Formats open tickets (English & Bahasa Melayu descriptions, faculty, block/floor, category, `priorityCount`) into a structured prompt requesting JSON output: grouped issue clusters, urgency (`URGENT`, `MODERATE`, `LOW`), and a concise 2-to-3-sentence daily maintenance priority brief for JPPHB/FSKTM staff.
     - **Offline / missing-key deterministic fallback (`LocalFallbackSummarizer`):** If `GEMINI_API_KEY` is blank/placeholder or HTTP fails/times out, group tickets by `dispenserId` + keyword match (English & Malay keywords like `bocor`/`leak`, `panas`/`warm`, `kosong`/`empty`, `perlahan`/`low pressure`) and output a clean summary string so the app, demo, and unit tests NEVER fail!
   - **`estimateBottleFromImage(byte[] jpegBytes, Callback<BottleScanResult> cb)` (FR 3.3 optional):**
     - Sends base64 JPEG to Gemini multimodal endpoint asking strictly for JSON `{ "volumeMl": 250|500|1000, "confidence": 0.0-1.0, "label": "..." }`.
     - Computes preview `co2SavedKg` and `moneySavedRm`. Falls back gracefully with a clear `"Scan unavailable offline, select volume manually"` message if offline or key missing.
2. `LocalFallbackSummarizer.java` (pure static Java class with zero Android imports so Kang Shi's JVM JUnit tests in `AiSummaryEvalTest` can test EN/BM grouping & urgency accuracy directly!).

**Inside `ui/admin/` (Module 5: FR 5.1, FR 5.2, FR 5.3):**
3. `AdminViewModel.java`:
   - Observes `TicketRepository.getAllTickets()`, `DispenserRepository.getPendingDispenserRequests()`, and `AuthRepository.getCurrentUser()`.
   - Triggers `AiService.summarizeTickets(...)` on load and on `btnRefreshAiSummary` click.
   - Computes KPIs (**FR 5.3**): `openTicketsCount`, `avgFixTimeHours` (from `updatedAt - createdAt` on resolved tickets), and `pendingPinsCount`.
4. `AdminDashboardFragment.java` + `RepairTicketAdapter.java` + `PendingPinAdapter.java`:
   - Renders `cardAiSummary` with live `tvAiSummaryBody` and urgency badges.
   - `switchDemoAdminRole`: Instant Student/JPPHB Admin toggle calling `AuthRepository.toggleDemoAdminMode(...)` (lets you switch views smoothly during the 30% Video Presentation demo!). If current role is `STUDENT`, shows a clear preview banner explaining it is Student view vs. Staff view.
   - **Repair tickets (`FR 5.1` & `FR 5.2`):**
     - `btnAssignTech`: Opens a clean dialog letting staff pick/enter a technician name and call `TicketRepository.assignTechnician(...)`.
     - `btnResolveWithPhoto`: Opens a dialog requiring **BOTH** a post-repair photo (gallery/camera picker) **AND** a non-empty resolution note before enabling submission (`TicketRepository.resolveTicket(...)`).
   - **Pending dispenser pins (`FR 5.1`):**
     - Shows each pending `DispenserRequestEntity` with submitter, location, water types, and verification photo thumbnail.
     - `btnApprovePin` / `btnRejectPin` call `DispenserRepository.reviewDispenserRequest(id, approve, cb)`.

**Inside `ui/auth/`:**
5. `LoginFragment.java`:
   - Email/Password sign-in (`btnSignIn`) and registration dialog/action (`btnRegister`) via `AuthRepository`.
   - Quick demo buttons: `btnDemoStudent` (`student@siswa.um.edu.my` / `STUDENT`) and `btnDemoAdmin` (`jpphb@um.edu.my` / `ADMIN`). Navigates cleanly to `MapFragment` on success.

*(Also remind yourself as PM: after all Wave 1 PRs are pushed, merge in order: Merge 1 `feat/ui-stitch-layouts` + `feat/data-room-firebase` -> Merge 2 `feat/map-fsktm-360` + `feat/report-impact` + `feat/ai-admin-auth` -> Merge 3 `feat/tests-qa-docs`.)*

---

### Phase 2: Verification

1. Run `.\gradlew.bat assembleDebug` and `.\gradlew.bat testDebugUnitTest` until both pass.
2. Confirm `BuildConfig.GEMINI_API_KEY` is never logged or printed in Logcat.
3. Run `git status` and confirm ONLY files under `ai/**`, `ui/admin/**`, `ui/auth/**` (and `docs/ai_logs/LOG_FAEYZA.md`) changed, with zero secret files staged.

---

### Phase 3: AI Usage Log, commit, and push

1. Create `docs/ai_logs/LOG_FAEYZA.md` with a 1-row Appendix 2(b) table:
   `| Member | Date | AI Tool | Prompt / Task Summary | Output Used | Human Verification & Fixes |`
2. Make 3 to 5 clean Conventional Commits on `feat/ai-admin-auth`:
   - `feat(ai): implement GeminiAiService REST client and EN/BM fallback summarizer`
   - `feat(ai): add optional bottle-size estimation call with offline fallback`
   - `feat(admin): build AdminDashboardFragment with AI summary, tech assign, and photo closeout`
   - `feat(auth): add LoginFragment with Firebase Auth and instant demo role switch`
   - `docs(ai-log): add Faeyza Appendix 2b entry`
3. Push:
   ```bash
   git push -u origin feat/ai-admin-auth
   ```
