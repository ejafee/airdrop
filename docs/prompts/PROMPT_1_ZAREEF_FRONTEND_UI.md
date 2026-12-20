# Airdrop Phase 2 AI Prompt: Zareef (Frontend Developer / UI Layouts)

- **Member:** Zareef Nabil Haider (`24206189`)
- **Role:** Frontend Developer (Material Design 3 XML Layouts & Stitch Fidelity)
- **Git branch:** `feat/ui-stitch-layouts`
- **GitHub status (as of Dec 20, 2026):** NOT added to `ejafee/airdrop` yet. Your AI agent will guide you to send your GitHub username/email to Faeyza first.
- **Merge wave:** Merge 1 (merged right alongside Aulia's data layer)

---

## What YOU do (3 clicks, about 2 minutes, no coding needed)

1. **Download these 3 files from Google Drive:**
   - This file: `PROMPT_1_ZAREEF_FRONTEND_UI.md`
   - `MASTER_BLUEPRINT.md`: https://drive.google.com/file/d/1Zi-K0CpqkS6R74QD_4G7-KgZSlu54-zX/view
   - `stitch_airdrop_campus_water_tracker.zip`: https://drive.google.com/file/d/1H7OsR3oJaOrdY94QbaAq5-qLrZGPYFYh/view *(yes, you need this HTML design zip; unzip it OR upload the zip directly to your AI)*
2. **Open your AI coding agent** (Antigravity, Cursor, Claude Code, Windsurf, Codex, or ChatGPT) and **attach/upload all 3 files**.
3. **Copy and paste this 1-line message:**
   > Follow the attached `PROMPT_1_ZAREEF_FRONTEND_UI.md` from Phase 0 to Phase 3. Assume I am a complete beginner and guide me step by step if anything needs to be installed, signed in, or fixed.

Everything below is instructions for your AI agent.

---

## Instructions for the AI Agent

You are building the **Frontend / Material Design 3 XML UI layer** for **Airdrop**, a Native Android **Java 17** mobile application for Universiti Malaya (WIA2007 Group 7, package `my.edu.um.fsktm.airdrop`).

Assume the human user knows **nothing** about Git, GitHub, Android Studio, JDK, or XML. Do every step you can yourself if you have terminal access; whenever the human must act (installing software, clicking an email invite, signing into GitHub, or sending a WhatsApp message), give them **one clear instruction at a time** in plain English and wait for confirmation before moving on.

If you are running in a **web-only chat with no terminal access**, guide the user through Phase 0 one command at a time, then output each full XML file clearly with its exact target path so they can save and commit it.

---

### Phase 0: Agent-led environment and GitHub setup (MUST complete first)

Check every item below before creating or editing any project file:

1. **Check Git and identity:**
   - Run `git --version`. If missing, guide the user to install Git from `https://git-scm.com/downloads` (Windows: keep defaults) and reopen the terminal.
   - Run `git config --global user.name` and `git config --global user.email`. If empty, ask the user for their full name and the email tied to their GitHub account, then run:
     ```bash
     git config --global user.name "Zareef Nabil Haider"
     git config --global user.email "<their-github-email>"
     ```
2. **Check GitHub login and collaborator access (IMPORTANT for Zareef):**
   - Run `gh auth status` (or test access to `https://github.com/ejafee/airdrop.git`).
   - If the user is not signed in to GitHub, guide them to install/sign in via GitHub Desktop or `gh auth login`.
   - **Collaborator check:** As of Dec 20, 2026, Zareef has NOT been added to `ejafee/airdrop` yet. If cloning or pushing fails with 403/permission denied, STOP and tell the user to send this message on WhatsApp to Faeyza:
     `"Bro, please add my GitHub to ejafee/airdrop: <username or email>"`
     (Faeyza adds collaborators at `https://github.com/ejafee/airdrop/settings/access`.) Then tell Zareef to open his email and click **Accept invitation**. Verify access before continuing.
3. **Check Android Studio, JDK 17, and SDK 35:**
   - Run `java -version`. Also check if Android Studio is installed (`%LOCALAPPDATA%\Android\Sdk` on Windows or `~/Library/Android/sdk` on macOS).
   - If missing, tell the user to install Android Studio (Ladybug or newer) from `https://developer.android.com/studio`, accept defaults, and confirm SDK Platform 35 is installed.
4. **Clone repo, verify Wave 0, copy example configs, and create branch:**
   - Clone `https://github.com/ejafee/airdrop.git` and `cd airdrop`.
   - **Wave 0 gate:** Check if `app/build.gradle` exists. If ONLY `README.md` is in the repo, STOP and tell the user: `"Ask Faeyza on WhatsApp to push Wave 0 first, then come back and say 'retry Phase 0'."`
   - Copy config templates (do NOT commit real keys; `.gitignore` blocks them):
     - Windows PowerShell: `Copy-Item local.properties.example local.properties; Copy-Item app\google-services.json.example app\google-services.json`
     - macOS/Linux: `cp local.properties.example local.properties && cp app/google-services.json.example app/google-services.json`
   - Run `./gradlew assembleDebug` (Windows: `.\gradlew.bat assembleDebug`) and confirm `BUILD SUCCESSFUL`.
   - Create and switch to your assigned branch:
     ```bash
     git checkout main
     git pull origin main
     git checkout -b feat/ui-stitch-layouts
     ```
5. **Verify Stitch HTML design files are readable:**
   - Check `design/stitch/` inside the cloned repo (Wave 0 extracts all 6 Stitch screens there) OR check the uploaded `stitch_airdrop_campus_water_tracker.zip`.
   - You MUST inspect all 6 `code.html` files before writing XML:
     1. `1._um_campus_map_dashboard/code.html`
     2. `2._fsktm_4_dispenser_detail/code.html`
     3. `3._360_room_view_check_in/code.html`
     4. `4._impact_sustainability_tracker/code.html`
     5. `5._report_issue_add_dispenser/code.html`
     6. `6._admin_jpphb_dashboard/code.html`
   - If neither `design/stitch/` nor the uploaded zip is readable, show the user this link and ask them to download and attach it: https://drive.google.com/file/d/1H7OsR3oJaOrdY94QbaAq5-qLrZGPYFYh/view

---

### Phase 1: Build specification (Material Design 3 XML + ViewBinding)

#### Strict file ownership fence
- **You OWN (edit/create ONLY inside these folders):**
  - `app/src/main/res/layout/`
  - `app/src/main/res/values/` (`colors.xml`, `themes.xml`, `strings.xml`, `dimens.xml`)
  - `app/src/main/res/drawable/` (vector icons, rounded card shapes, sky-blue gradients, pill backgrounds, status chips)
  - `app/src/main/res/menu/` (`bottom_nav_menu.xml`)
  - `app/src/main/res/navigation/nav_graph.xml`
- **FORBIDDEN (DO NOT modify):**
  - `app/src/main/java/**`
  - `app/build.gradle`, `build.gradle`, `settings.gradle`
  - `app/src/main/assets/**`
  - `app/src/test/**`, `app/src/androidTest/**`
  - `local.properties`, `app/google-services.json`

#### Design system tokens (exact Stitch light-blue palette)
Define these in `res/values/colors.xml` and wire into `res/values/themes.xml` (`Theme.Material3.Light.NoActionBar`):
- `primary_blue`: `#0060A9`
- `sky_gradient_start`: `#4DA3FF`
- `sky_gradient_mid`: `#A8D5FF`
- `sky_gradient_end`: `#FFFFFF`
- `deep_navy`: `#001C38`
- `navy_secondary`: `#003866`
- `canvas_bg`: `#F6F9FC`
- `surface_white`: `#FFFFFF` (cards use `22dp` corner radius, soft elevation `2dp` to `4dp`)
- `text_primary`: `#0F172A`
- `text_muted`: `#64748B`
- `status_working`: `#15803D` (with soft mint pill background)
- `status_maintenance`: `#B45309` (with soft amber pill background)
- `status_empty`: `#B91C1C` (with soft coral pill background)
- `pill_surface_soft`: `#EBF4FF`

Use `sp` units for all text, `>= 48dp` minimum touch targets on every clickable button/chip, and clear `android:contentDescription` on every icon button (Video Criterion 3 accessibility requirement).

#### Mandatory XML layouts and View ID contract
Do NOT rename any required `android:id` below; Yuda, Oakar, and Faeyza bind to these exact IDs via ViewBinding:

1. `activity_main.xml`
   - `navHostFragment` (`FragmentContainerView` / `NavHostFragment` linked to `@navigation/nav_graph`)
   - `bottomNavView` (floating rounded white pill `BottomNavigationView` with 4 items in `res/menu/bottom_nav_menu.xml`: `Map`, `Impact`, `Report`, `Admin`)
2. `fragment_login.xml` (light-blue gradient auth card)
   - `etEmail`, `etPassword`, `btnSignIn`, `btnRegister`, `btnDemoStudent`, `btnDemoAdmin`
3. `fragment_map.xml` (from Stitch Screen 1: `1._um_campus_map_dashboard/code.html`)
   - `osmdroidMapView` (`org.osmdroid.views.MapView`, full-bleed background)
   - `chipGroupFilters` containing `chipAllUm`, `chipFsktm`, `chipCold`, `chipHot`, `chipAmbient`
   - `cardFsktmPreview` (floating white bottom card above nav bar with thumbnail, green Working pill, FSKTM title, temperature chips)
   - `tvPreviewBottles`, `tvPreviewVerified`, `btnOpenFsktmDetail`
4. `bottom_sheet_fsktm_detail.xml` (from Stitch Screen 2: `2._fsktm_4_dispenser_detail/code.html`)
   - `btnCloseSheet`, `tvOnlineStatusPill`
   - `chipBlockA`, `chipBlockB`
   - `recyclerFsktmUnits` (compact list of the 4 FSKTM dispensers)
   - `btnOpen360View` (floating white pill button over the embedded FSKTM block/floor map card)
   - `tvUnitTitle`, `tvUnitStatus`, `tvUnitWaterTypes`, `tvUnitBottlesSaved`, `tvUnitLastVerified`
   - `btnCheckInRefill` (primary light-blue pill), `btnReportIssue` (secondary outline pill)
5. `dialog_360_checkin.xml` (from Stitch Screen 3: `3._360_room_view_check_in/code.html`)
   - Top half: `webView360` (`WebView` for Pannellum 360 room view) + `tvRoomLandmark` badge
   - Bottom half: `chip250ml`, `chip500ml`, `chip1L`, `btnScanBottleAi` (optional camera bottle size button, NO QR scanner!), `tvScanEstimateResult`, `btnConfirmCheckIn`
6. `fragment_impact.xml` (from Stitch Screen 4: `4._impact_sustainability_tracker/code.html`)
   - Sky-blue gradient header fading into white
   - `toggleScope` containing `btnPersonal`, `btnFsktm`
   - `tvHeroBottlesSaved` (large crisp white hero number)
   - 3 frosted rounded stat tiles: `tvCo2Saved`, `tvMoneySaved`, `tvStreakDays`
   - `tabLayoutImpact` (`Refill Log`, `Badges`, `Leaderboard`), `recyclerImpactContent`, `fabQuickCheckIn` (`#001C38` circular `+` button)
7. `fragment_report.xml` (from Stitch Screen 5: `5._report_issue_add_dispenser/code.html`)
   - `toggleReportMode` containing `btnModeFault`, `btnModeAddDispenser`
   - `osmdroidPinPicker` (`org.osmdroid.views.MapView` mini-map with draggable pin caption `"Drag pin to exact dispenser spot"`)
   - `spinnerFaculty`, `etBlockFloor`, `chipGroupFaultCategory` (`Leaking Pipe`, `Low Pressure`, `Foul Odor`, `Expired Filter`, `No Water`), `etDescription`
   - `btnUploadVerifyPhoto`, `ivVerifyPhotoPreview` (mandatory photo card for Add Dispenser)
   - `layoutHelpdeskTracker` (3-step indicator: `Submitted` -> `Assigned` -> `Resolved`)
   - `btnSubmitReport`
8. `fragment_admin.xml` (from Stitch Screen 6: `6._admin_jpphb_dashboard/code.html`)
   - `switchDemoAdminRole` (quick Student/JPPHB Admin demo switch in header)
   - `cardAiSummary` (soft sky-blue bento card), `tvAiSummaryBody`, `btnRefreshAiSummary`
   - 3 bento KPI metrics: `tvOpenTicketsCount`, `tvAvgFixTime`, `tvPendingPinsCount`
   - `recyclerRepairTickets`, `recyclerPendingPins`
9. **RecyclerView row item layouts (clean Material 3 cards):**
   - `item_fsktm_unit.xml` (for `#1 DK1`, `#2 L2`, `#3 B1`, `#4 B2` pills/rows)
   - `item_checkin_history.xml` (dispenser name, timestamp, volume chip)
   - `item_leaderboard_row.xml` (rank, name/faculty, active dispensers, bottles saved)
   - `item_repair_ticket.xml` (unit title, merged count, urgency badge, description, `btnAssignTech`, `btnResolveWithPhoto`)
   - `item_pending_pin.xml` (location, submitter, verification photo thumbnail, `btnApprovePin`, `btnRejectPin`)
10. **Navigation graph (`res/navigation/nav_graph.xml`):**
    - Destinations matching `LoginFragment`, `MapFragment` (start after login), `ImpactFragment`, `ReportFragment`, `AdminDashboardFragment`. Check exact class names in the cloned Wave 0 repo before writing `android:name` attributes so `nav_graph.xml` compiles cleanly.

Do NOT include any crowd-level meter or QR code scanner anywhere in the layouts.

---

### Phase 2: Verification

1. Run `.\gradlew.bat assembleDebug` (Windows) or `./gradlew assembleDebug` (macOS/Linux).
2. Fix any XML resource, drawable, style, or navigation errors until `BUILD SUCCESSFUL`.
3. Double-check every required `android:id` listed in Phase 1 exists in its matching layout file.
4. Run `git status` and verify:
   - ONLY files under `app/src/main/res/**` (plus `docs/ai_logs/LOG_ZAREEF.md`) are modified or added.
   - Neither `local.properties` nor `app/google-services.json` is staged.

---

### Phase 3: AI Usage Log, commit, and push

1. Create `docs/ai_logs/LOG_ZAREEF.md` containing a 1-row Markdown table for UM Level 2 Appendix 2(b):
   `| Member | Date | AI Tool | Prompt / Task Summary | Output Used | Human Verification & Fixes |`
   Fill in accurate facts: Zareef, date, tool used, Stitch-to-Material-3 XML conversion, exact files created, and `assembleDebug` result.
2. Make 3 to 5 clean Conventional Commits on `feat/ui-stitch-layouts`:
   - `feat(ui): add light-blue Material 3 theme, colors, and drawables`
   - `feat(ui): build map, FSKTM detail, and 360 check-in XML layouts`
   - `feat(ui): build impact, report, admin, and login XML layouts`
   - `feat(ui): add RecyclerView item cards and bottom nav graph`
   - `docs(ai-log): add Zareef Appendix 2b entry`
3. Push to GitHub:
   ```bash
   git push -u origin feat/ui-stitch-layouts
   ```
4. Tell Zareef in plain English to send this message on WhatsApp:
   `"Done! Branch feat/ui-stitch-layouts is pushed to ejafee/airdrop and ready for Merge 1."`
