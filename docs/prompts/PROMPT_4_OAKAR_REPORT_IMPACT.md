# Airdrop Phase 2 AI Prompt: Oakar (Report Issue, Add Dispenser & Impact Tracker)

- **Member:** Thet Htun Oakar (`24209805`)
- **Role:** System Developer (Module 2: Crowdsourced Reporting & UM Helpdesk Tracker, FR 1.4 Submission UI, Module 4: 1-Tap Check-In & Impact Tracker)
- **Git branch:** `feat/report-impact`
- **GitHub status (as of Dec 20, 2026):** Pending invite sent to `@RORRE-ERROR` (`thettunoakar.tom@gmail.com`). Your AI agent will guide you to accept it first.
- **Merge wave:** Merge 2 (merged after Merge 1: Zareef + Aulia)

---

## What YOU do (3 clicks, about 2 minutes, no coding needed)

1. **Download these 3 files from Google Drive:**
   - This file: `PROMPT_4_OAKAR_REPORT_IMPACT.md`
   - `MASTER_BLUEPRINT.md`: https://drive.google.com/file/d/1Zi-K0CpqkS6R74QD_4G7-KgZSlu54-zX/view
   - `stitch_airdrop_campus_water_tracker.zip`: https://drive.google.com/file/d/1H7OsR3oJaOrdY94QbaAq5-qLrZGPYFYh/view *(reference screens 3, 4, and 5)*
2. **Open your AI coding agent** (Antigravity, Cursor, Claude Code, Windsurf, Codex, or ChatGPT) and **attach/upload all 3 files**.
3. **Copy and paste this 1-line message:**
   > Follow the attached `PROMPT_4_OAKAR_REPORT_IMPACT.md` from Phase 0 to Phase 3. Assume I am a complete beginner and guide me step by step if anything needs to be installed, signed in, or fixed.

Everything below is instructions for your AI agent.

---

## Instructions for the AI Agent

You are building **Module 2 (Issue Reporting & UM Helpdesk Tracker)**, **FR 1.4 (Add New Dispenser submission UI)**, and **Module 4 (1-Tap Check-In & Impact Tracker)** for **Airdrop**, a Native Android **Java 17** mobile app for Universiti Malaya (WIA2007 Group 7, package `my.edu.um.fsktm.airdrop`).

Assume the human user knows **nothing** about Git, GitHub, or Android Studio. Run checks yourself if you have terminal access; whenever the human must act, give **one clear instruction at a time** in plain English and wait for confirmation.

If you are in a **web-only chat with no terminal access**, guide the user through Phase 0 one command at a time, then output each full Java file clearly with its exact target path.

---

### Phase 0: Agent-led environment and GitHub setup (MUST complete first)

1. **Check Git and identity:**
   - Run `git --version`. If missing, guide installation from `https://git-scm.com/downloads`.
   - Set identity if blank:
     ```bash
     git config --global user.name "Thet Htun Oakar"
     git config --global user.email "thettunoakar.tom@gmail.com"
     ```
2. **Check GitHub login and collaborator access:**
   - Check `gh auth status` or access to `https://github.com/ejafee/airdrop.git`.
   - **Collaborator check:** An invite was sent to `@RORRE-ERROR` (`thettunoakar.tom@gmail.com`). If cloning or pushing fails with 403/permission denied, tell Oakar to open `https://github.com/ejafee/airdrop/invitations` (or his Gmail) and click **Accept invitation**.
3. **Check Android Studio, JDK 17, and SDK 35:**
   - Run `java -version` and confirm Android Studio / SDK 35 is installed. Guide installation from `https://developer.android.com/studio` if missing.
4. **Clone repo, verify Wave 0, copy example configs, and create branch:**
   - Clone `https://github.com/ejafee/airdrop.git` and `cd airdrop`.
   - **Wave 0 gate:** Confirm `app/build.gradle` exists. If ONLY `README.md` exists, STOP and tell Oakar to ask Faeyza on WhatsApp to push Wave 0 first.
   - Copy config templates (NEVER commit real keys):
     - Windows PowerShell: `Copy-Item local.properties.example local.properties; Copy-Item app\google-services.json.example app\google-services.json`
     - macOS/Linux: `cp local.properties.example local.properties && cp app/google-services.json.example app/google-services.json`
   - Run `.\gradlew.bat assembleDebug` (or `./gradlew assembleDebug`) and confirm `BUILD SUCCESSFUL`.
   - Switch to your branch:
     ```bash
     git checkout main
     git pull origin main
     git checkout -b feat/report-impact
     ```
5. **Inspect Stitch reference screens:**
   - Read `3._360_room_view_check_in/code.html`, `4._impact_sustainability_tracker/code.html`, and `5._report_issue_add_dispenser/code.html` from `design/stitch/` in the repo (or from the attached zip).

---

### Phase 1: Build specification (Modules 2 & 4 + FR 1.4 submission UI)

#### Strict file ownership fence
- **You OWN (edit/create ONLY inside these folders):**
  - `app/src/main/java/my/edu/um/fsktm/airdrop/ui/report/`
  - `app/src/main/java/my/edu/um/fsktm/airdrop/ui/impact/`
- **FORBIDDEN (DO NOT modify):**
  - `data/**`, `ai/**`, `sync/**`, `ui/map/**`, `ui/admin/**`, `ui/auth/**`, `app/src/main/res/values/**`, `app/build.gradle`
  - `local.properties`, `app/google-services.json`

#### Locked View IDs (from `MASTER_BLUEPRINT.md` Section 6)
- `fragment_report.xml`: `toggleReportMode` (`btnModeFault`, `btnModeAddDispenser`), `osmdroidPinPicker`, `spinnerFaculty`, `etBlockFloor`, `chipGroupFaultCategory`, `etDescription`, `btnUploadVerifyPhoto`, `ivVerifyPhotoPreview`, `layoutHelpdeskTracker`, `btnSubmitReport`
- `dialog_360_checkin.xml`: `chip250ml`, `chip500ml`, `chip1L`, `btnScanBottleAi`, `tvScanEstimateResult`, `btnConfirmCheckIn`
- `fragment_impact.xml`: `toggleScope` (`btnPersonal`, `btnFsktm`), `tvHeroBottlesSaved`, `tvCo2Saved`, `tvMoneySaved`, `tvStreakDays`, `tabLayoutImpact`, `recyclerImpactContent`, `fabQuickCheckIn`

#### Classes to build

**Inside `ui/report/` (Module 2: FR 2.1, FR 2.2, FR 2.3 + FR 1.4 submission):**
1. `ReportViewModel.java`:
   - Holds mode (`FAULT` vs. `ADD_DISPENSER`), selected `latitude`/`longitude`, `localPhotoPath`, optional `panoramaPath`, fault category, and observes `TicketRepository.getAllTickets()` for the UM Helpdesk tracker.
2. `ReportFragment.java`:
   - Segmented toggle (`btnModeFault` vs. `btnModeAddDispenser`):
     - **Report Fault mode (FR 2.1):** Shows 5 fault chips (`Leaking Pipe`, `Low Pressure`, `Foul Odor`, `Expired Filter`, `No Water`), description field, optional photo, and submits via `TicketRepository.submitOrMergeTicket(...)`.
     - **Add Dispenser mode (FR 1.4):** Shows water-type checkboxes (`Cold`, `Hot`, `Ambient`), requires a **mandatory verification photo** (blocks submit with clear message if missing!), optional gallery panorama picker (`PickVisualMedia`, no in-app 360 stitcher!), and submits via `DispenserRepository.submitNewDispenserRequest(...)`.
   - **Draggable OSMDroid map pin:** Initializes `osmdroidPinPicker` centered at GPS (or passed Bundle args from Yuda's `FsktmDetailBottomSheet`, or FSKTM default `3.1282, 101.6505`), allowing manual drag/tap pin correction so users fix GPS drift. (Create a tiny local listener if `DraggablePinHelper` is not yet merged from Yuda's branch; avoid importing Yuda's branch-only classes that might break compilation before Merge 2.)
   - Runtime permissions: Cleanly requests `CAMERA` and `ACCESS_FINE_LOCATION` when needed (falls back safely if denied).
   - **FR 2.2 merge feedback:** When `submitOrMergeTicket` returns `merged == true`, display a Snackbar like `"Merged with existing ticket #UM-4092. Priority counter increased!"`
   - **Offline feedback (NFR 2):** If offline, show `"Saved offline. Will auto-sync when connected."`
   - **FR 2.3 Helpdesk tracker (`layoutHelpdeskTracker`):** Renders the user's latest ticket progress step-by-step (`Submitted -> Assigned -> Resolved`) matching the current UM Helpdesk improvement goal.

**Inside `ui/impact/` (Module 4: FR 4.1, FR 4.2, FR 4.3):**
3. `ImpactViewModel.java`:
   - Observes `CheckInRepository.getUserCheckIns(uid)` and `CheckInRepository.getFacultyLeaderboard()`, plus `AuthRepository.getCurrentUser()`.
   - Computes **Personal** vs. **FSKTM** totals: plastic bottles saved, `CO2` (`bottles * 0.082` kg), `RM` (`bottles * 2.00`), streak days, and badge unlock states (`Zero-Plastic Week`, `FSKTM Pioneer`, `First Refill`, `Hydration Champion`).
4. `ImpactFragment.java` + `ImpactAdapters.java` (`RefillLogAdapter`, `BadgeAdapter`, `LeaderboardAdapter`):
   - `toggleScope` switches `tvHeroBottlesSaved`, `tvCo2Saved`, `tvMoneySaved`, and `tvStreakDays` between `Personal` and `FSKTM`.
   - `tabLayoutImpact` switches `recyclerImpactContent` cleanly between `Refill Log`, `Badges`, and `Leaderboard`.
   - `fabQuickCheckIn` opens `CheckInBottomSheet`.
5. `CheckInBottomSheet.java` (FR 4.1 + FR 3.3 optional scan):
   - Inflates `dialog_360_checkin.xml` (or binds the bottom-sheet portion) with 1-tap `chip250ml`, `chip500ml`, `chip1L`. **NO QR code scanner or NFC scanner!**
   - `btnScanBottleAi` (optional): Captures/picks a bottle photo, compresses to JPEG bytes, calls `AiService.estimateBottleFromImage(...)`, displays estimated size + CO2/RM preview in `tvScanEstimateResult`, and pre-selects the matching volume chip. Falls back gracefully to manual chips if offline or AI key is missing.
   - `btnConfirmCheckIn` calls `CheckInRepository.logRefillCheckIn(...)` passing the selected `dispenserId` (defaulting to nearest/FSKTM Unit #1 if launched from Impact FAB), user GPS coords (for proximity check), and shows a clear confirmation or cooldown message.

Also include a pure static helper class `ImpactCalculator.java` inside `ui/impact/` (`bottlesEquivalent(int ml)`, `co2Kg(int bottles)`, `moneyRm(int bottles)`, `isWithinCooldown(long lastMillis, long nowMillis, long cooldownMs)`) so Kang Shi's JUnit tests can verify exact math!

---

### Phase 2: Verification

1. Run `.\gradlew.bat assembleDebug` (or `./gradlew assembleDebug`) until `BUILD SUCCESSFUL`.
2. Double-check zero QR scanner references and zero crowd-level meters exist in your code.
3. Run `git status` and confirm ONLY files under `ui/report/**`, `ui/impact/**` (and `docs/ai_logs/LOG_OAKAR.md`) changed, with zero secret files staged.

---

### Phase 3: AI Usage Log, commit, and push

1. Create `docs/ai_logs/LOG_OAKAR.md` with a 1-row Appendix 2(b) table:
   `| Member | Date | AI Tool | Prompt / Task Summary | Output Used | Human Verification & Fixes |`
2. Make 3 to 5 clean Conventional Commits on `feat/report-impact`:
   - `feat(report): add fault report and add-dispenser toggle with draggable pin`
   - `feat(report): add 5m merge feedback, offline notice, and helpdesk tracker`
   - `feat(impact): add 1-tap refill check-in sheet with optional AI bottle scan`
   - `feat(impact): add impact tracker, badges, leaderboard, and ImpactCalculator`
   - `docs(ai-log): add Oakar Appendix 2b entry`
3. Push:
   ```bash
   git push -u origin feat/report-impact
   ```
4. Tell Oakar to message WhatsApp:
   `"Done! Branch feat/report-impact is pushed to ejafee/airdrop and ready for Merge 2."`
